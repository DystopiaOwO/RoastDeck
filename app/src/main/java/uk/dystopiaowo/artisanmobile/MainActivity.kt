package uk.dystopiaowo.artisanmobile

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import uk.dystopiaowo.artisanmobile.domain.BluetoothDeviceInfo
import uk.dystopiaowo.artisanmobile.driver.ChannelReading
import uk.dystopiaowo.artisanmobile.driver.ModbusDeviceRepository
import uk.dystopiaowo.artisanmobile.driver.ModbusPollingSession
import uk.dystopiaowo.artisanmobile.driver.ModbusSample
import uk.dystopiaowo.artisanmobile.driver.ModbusSampleListener
import uk.dystopiaowo.artisanmobile.profile.ActiveProfileManager
import uk.dystopiaowo.artisanmobile.profile.DeviceProfile
import uk.dystopiaowo.artisanmobile.profile.DeviceProfileHydrator
import uk.dystopiaowo.artisanmobile.profile.DeviceProfileRegistry
import uk.dystopiaowo.artisanmobile.profile.SharedPreferencesActiveProfileIdStore
import uk.dystopiaowo.artisanmobile.transport.AndroidBluetoothDeviceRepository
import uk.dystopiaowo.artisanmobile.transport.BluetoothAccessException
import uk.dystopiaowo.artisanmobile.transport.BluetoothDeviceRepository
import uk.dystopiaowo.artisanmobile.transport.BluetoothPermissionController
import uk.dystopiaowo.artisanmobile.transport.BluetoothSppTransportRegistry
import uk.dystopiaowo.artisanmobile.transport.BluetoothClassicSppTransport
import uk.dystopiaowo.artisanmobile.transport.SppConnectionSnapshot
import uk.dystopiaowo.artisanmobile.transport.SppConnectionState
import uk.dystopiaowo.artisanmobile.transport.SelectedDeviceAddressState
import uk.dystopiaowo.artisanmobile.ui.demo.ThemeDemoActivity

class MainActivity : Activity() {
    private lateinit var permissionController: BluetoothPermissionController
    private lateinit var deviceRepository: BluetoothDeviceRepository
    private lateinit var activeProfileManager: ActiveProfileManager
    private lateinit var activeProfile: DeviceProfile
    private lateinit var statusView: TextView
    private lateinit var deviceList: LinearLayout
    private lateinit var permissionButton: Button
    private lateinit var connectionStatusView: TextView
    private lateinit var selectedDeviceView: TextView
    private lateinit var lastUpdateView: TextView
    private lateinit var channelOneView: TextView
    private lateinit var channelTwoView: TextView
    private lateinit var connectButton: Button
    private lateinit var disconnectButton: Button
    private lateinit var debugToggleButton: Button
    private lateinit var debugPanel: LinearLayout
    private lateinit var debugMacView: TextView
    private lateinit var debugTxView: TextView
    private lateinit var debugRxView: TextView
    private lateinit var debugResponseTimeView: TextView
    private lateinit var debugCrcView: TextView
    private lateinit var debugErrorView: TextView
    private var activeTransport: BluetoothClassicSppTransport? = null
    private var removeTransportListener: (() -> Unit)? = null
    private var selectedDeviceAddress: String? = null
    private var selectedDevice: BluetoothDeviceInfo? = null
    private var pollingSession: ModbusPollingSession? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        selectedDeviceAddress = SelectedDeviceAddressState.restore(
            savedInstanceState?.getString(KEY_SELECTED_DEVICE_ADDRESS),
        )
        permissionController = BluetoothPermissionController(this)
        val profileRegistry = DeviceProfileRegistry()
        activeProfileManager = ActiveProfileManager(
            profileRegistry,
            SharedPreferencesActiveProfileIdStore(this),
        )
        activeProfile = DeviceProfileHydrator(
            registry = profileRegistry,
            activeProfileManager = activeProfileManager,
        ).hydrateDirectory(filesDir.resolve(PROFILE_DIRECTORY_NAME)).activeProfile
        deviceRepository = AndroidBluetoothDeviceRepository(this, permissionController)
        setContentView(buildContentView())
        renderPermissionState()
    }

    override fun onResume() {
        super.onResume()
        if (::statusView.isInitialized) {
            renderPermissionState()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString(KEY_SELECTED_DEVICE_ADDRESS, selectedDeviceAddress)
        super.onSaveInstanceState(outState)
    }

    override fun onDestroy() {
        stopPolling()
        removeTransportListener?.invoke()
        removeTransportListener = null
        if (isFinishing) {
            activeTransport?.disconnect()
        }
        super.onDestroy()
    }

    private fun buildContentView(): View {
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 32, 32, 32)
        }

        content.addView(TextView(this).apply {
            text = "Artisan Mobile"
            textSize = 28f
        })
        content.addView(TextView(this).apply {
            text = "目前 Profile：${activeProfile.displayName}"
            textSize = 16f
        })

        selectedDeviceView = TextView(this).apply {
            text = "裝置：—"
            textSize = 16f
            setPadding(0, 16, 0, 0)
        }
        content.addView(selectedDeviceView)

        connectionStatusView = TextView(this).apply {
            text = "連線狀態：Disconnected"
            textSize = 16f
        }
        content.addView(connectionStatusView)

        lastUpdateView = TextView(this).apply {
            text = "Last update：—"
            textSize = 16f
        }
        content.addView(lastUpdateView)

        content.addView(TextView(this).apply {
            text = "溫度"
            textSize = 20f
            setPadding(0, 20, 0, 8)
        })
        channelOneView = createChannelView("Channel 1")
        channelTwoView = createChannelView("Channel 2")
        content.addView(channelOneView)
        content.addView(channelTwoView)

        val connectionControls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        connectButton = Button(this).apply {
            text = "Connect"
            setOnClickListener { selectedDevice?.let(::connectDevice) ?: showNoSelectedDevice() }
        }
        disconnectButton = Button(this).apply {
            text = "Disconnect"
            setOnClickListener { selectedDevice?.let(::disconnectDevice) ?: showNoSelectedDevice() }
        }
        connectionControls.addView(connectButton)
        connectionControls.addView(disconnectButton)
        content.addView(connectionControls)

        debugToggleButton = Button(this).apply {
            text = "顯示 Debug 資訊"
            setOnClickListener { toggleDebugPanel() }
        }
        content.addView(debugToggleButton)

        debugPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
        }
        debugMacView = addDebugField(debugPanel, "MAC：—")
        debugTxView = addDebugField(debugPanel, "Last TX HEX：—")
        debugRxView = addDebugField(debugPanel, "Last RX HEX：—")
        debugResponseTimeView = addDebugField(debugPanel, "Response time：—")
        debugCrcView = addDebugField(debugPanel, "CRC：—")
        debugErrorView = addDebugField(debugPanel, "Error：—")
        content.addView(debugPanel)

        statusView = TextView(this).apply {
            textSize = 16f
            setPadding(0, 32, 0, 16)
        }
        content.addView(statusView)

        permissionButton = Button(this).apply {
            text = "授予 Bluetooth 權限"
            setOnClickListener { requestBluetoothPermissions() }
        }
        content.addView(permissionButton)

        content.addView(Button(this).apply {
            text = "重新整理已配對裝置"
            setOnClickListener { refreshDevices() }
        })

        content.addView(Button(this).apply {
            text = "Channel mapping 設定"
            setOnClickListener {
                statusView.text = "Channel mapping：目前保留 Channel 1 / Channel 2，尚未指定 BT / ET"
            }
        })

        content.addView(Button(this).apply {
            text = "開啟 ArtisanTheme demo"
            setOnClickListener { startActivity(Intent(this@MainActivity, ThemeDemoActivity::class.java)) }
        })

        content.addView(TextView(this).apply {
            text = "符合目前 Profile 的已配對裝置"
            textSize = 20f
            setPadding(0, 24, 0, 8)
        })

        deviceList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val scroll = ScrollView(this).apply { addView(deviceList) }
        content.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        return content
    }

    private fun createChannelView(title: String): TextView = TextView(this).apply {
        text = "$title\nRaw：—\nScaled：— °C"
        textSize = 18f
        setPadding(0, 8, 0, 8)
    }

    private fun addDebugField(parent: LinearLayout, initialText: String): TextView = TextView(this).apply {
        text = initialText
        textSize = 14f
        setPadding(0, 4, 0, 4)
        parent.addView(this)
    }

    private fun toggleDebugPanel() {
        val expanded = debugPanel.visibility != View.VISIBLE
        debugPanel.visibility = if (expanded) View.VISIBLE else View.GONE
        debugToggleButton.text = if (expanded) "隱藏 Debug 資訊" else "顯示 Debug 資訊"
    }

    private fun requestBluetoothPermissions() {
        val missing = permissionController.missingRuntimePermissions()
        if (missing.isEmpty()) {
            renderPermissionState()
        } else {
            requestPermissions(missing, REQUEST_BLUETOOTH_PERMISSIONS)
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_BLUETOOTH_PERMISSIONS) {
            renderPermissionState()
        }
    }

    private fun renderPermissionState() {
        val missing = permissionController.missingRuntimePermissions()
        val granted = missing.isEmpty()
        permissionButton.visibility = if (granted) View.GONE else View.VISIBLE
        statusView.text = if (granted) {
            "Bluetooth 權限已取得"
        } else {
            "需要 Android Bluetooth 權限才能列出已配對裝置"
        }
        if (granted) refreshDevices() else showDevices(emptyList())
    }

    private fun refreshDevices() {
        try {
            showDevices(deviceRepository.listPairedDevices(activeProfile))
            statusView.text = "Bluetooth 權限已取得"
        } catch (error: BluetoothAccessException) {
            showDevices(emptyList())
            statusView.text = "無法讀取 Bluetooth：${error.message}"
        }
    }

    private fun showDevices(devices: List<BluetoothDeviceInfo>) {
        deviceList.removeAllViews()
        if (devices.isEmpty()) {
            deviceList.addView(TextView(this).apply { text = "目前沒有符合 Profile 的已配對裝置" })
            return
        }
        devices.forEach { device ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(0, 12, 0, 12)
            }
            row.addView(TextView(this).apply {
                text = "${device.name}\n${device.address}"
                textSize = 18f
            })

            val controls = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            controls.addView(Button(this).apply {
                text = "連線"
                setOnClickListener { connectDevice(device) }
            })
            controls.addView(Button(this).apply {
                text = "中斷"
                setOnClickListener { disconnectDevice(device) }
            })
            controls.addView(Button(this).apply {
                text = "重新連線"
                setOnClickListener { reconnectDevice(device) }
            })
            row.addView(controls)
            deviceList.addView(row)

            if (device.address == selectedDeviceAddress) {
                bindTransport(device)
            }
        }
    }

    private fun connectDevice(device: BluetoothDeviceInfo) {
        selectedDeviceAddress = device.address
        bindTransport(device)
        activeTransport?.connect()
    }

    private fun disconnectDevice(device: BluetoothDeviceInfo) {
        selectedDeviceAddress = device.address
        bindTransport(device)
        activeTransport?.disconnect()
    }

    private fun reconnectDevice(device: BluetoothDeviceInfo) {
        selectedDeviceAddress = device.address
        bindTransport(device)
        activeTransport?.reconnect()
    }

    private fun bindTransport(device: BluetoothDeviceInfo) {
        val transport = BluetoothSppTransportRegistry.getOrCreate(this, activeProfile, device)
        selectedDevice = device
        selectedDeviceView.text = "裝置：${device.name}"
        debugMacView.text = "MAC：${device.address}"
        if (activeTransport === transport) {
            renderConnectionState(transport.snapshot())
            return
        }

        stopPolling()
        removeTransportListener?.invoke()
        removeTransportListener = null
        activeTransport = transport
        removeTransportListener = transport.addStateListener { snapshot ->
            runOnUiThread { renderConnectionState(snapshot) }
        }
    }

    private fun renderConnectionState(snapshot: SppConnectionSnapshot) {
        val state = when (snapshot.state) {
            SppConnectionState.DISCONNECTED -> "Disconnected"
            SppConnectionState.CONNECTING -> "Connecting"
            SppConnectionState.CONNECTED -> "Connected"
            SppConnectionState.ERROR -> "Error"
        }
        connectionStatusView.text = if (snapshot.lastError.isNullOrBlank()) {
            "連線狀態：$state"
        } else {
            "連線狀態：$state\n${snapshot.lastError}"
        }
        connectButton.isEnabled = snapshot.state != SppConnectionState.CONNECTING
        disconnectButton.isEnabled = snapshot.state != SppConnectionState.DISCONNECTED
        if (snapshot.state == SppConnectionState.CONNECTED) {
            selectedDevice?.let { startPolling(it) }
        } else {
            stopPolling()
        }
    }

    private fun startPolling(device: BluetoothDeviceInfo) {
        if (pollingSession != null) return
        val transport = activeTransport ?: return
        val repository = ModbusDeviceRepository(
            profile = activeProfile,
            transport = transport,
            timeSource = { System.currentTimeMillis() },
        )
        pollingSession = ModbusPollingSession(repository).also { session ->
            session.start(ModbusSampleListener { sample ->
                runOnUiThread { renderSample(sample, device) }
            })
        }
    }

    private fun stopPolling() {
        pollingSession?.close()
        pollingSession = null
    }

    private fun renderSample(sample: ModbusSample, device: BluetoothDeviceInfo) {
        lastUpdateView.text = "Last update：${DateFormat.getTimeInstance(DateFormat.MEDIUM).format(Date(sample.timestampMillis))}"
        selectedDeviceView.text = "裝置：${device.name}"
        channelOneView.text = formatChannel("Channel 1", sample.readings.getOrNull(0))
        channelTwoView.text = formatChannel("Channel 2", sample.readings.getOrNull(1))
        debugMacView.text = "MAC：${device.address}"
        debugTxView.text = "Last TX HEX：${sample.debug.lastTxHex ?: "—"}"
        debugRxView.text = "Last RX HEX：${sample.debug.lastRxHex ?: "—"}"
        debugResponseTimeView.text = "Response time：${sample.debug.responseTimeMs?.let { "$it ms" } ?: "—"}"
        debugCrcView.text = "CRC：${when (sample.debug.crcValid) {
            true -> "OK"
            false -> "FAIL"
            null -> "—"
        }}"
        debugErrorView.text = "Error：${sample.debug.lastError ?: "—"}"
    }

    private fun formatChannel(title: String, reading: ChannelReading?): String {
        if (reading == null) return "$title\nRaw：—\nScaled：— °C"
        val raw = reading.rawValue?.toString() ?: "—"
        val scaled = reading.scaledValue?.let { String.format(Locale.US, "%.1f °C", it) } ?: "—"
        val error = reading.error?.let { "\nError：$it" } ?: ""
        return "$title\nRaw：$raw\nScaled：$scaled$error"
    }

    private fun showNoSelectedDevice() {
        statusView.text = "請先從已配對裝置選擇要連線的裝置"
    }

    companion object {
        private const val REQUEST_BLUETOOTH_PERMISSIONS = 1001
        private const val KEY_SELECTED_DEVICE_ADDRESS = "selectedDeviceAddress"
        private const val PROFILE_DIRECTORY_NAME = "device-profiles"
    }
}
