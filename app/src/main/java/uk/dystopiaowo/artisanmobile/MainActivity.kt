package uk.dystopiaowo.artisanmobile

import android.app.Activity
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import uk.dystopiaowo.artisanmobile.domain.BluetoothDeviceInfo
import uk.dystopiaowo.artisanmobile.profile.ActiveProfileManager
import uk.dystopiaowo.artisanmobile.profile.DeviceProfile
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

class MainActivity : Activity() {
    private lateinit var permissionController: BluetoothPermissionController
    private lateinit var deviceRepository: BluetoothDeviceRepository
    private lateinit var activeProfileManager: ActiveProfileManager
    private lateinit var activeProfile: DeviceProfile
    private lateinit var statusView: TextView
    private lateinit var deviceList: LinearLayout
    private lateinit var permissionButton: Button
    private lateinit var connectionStatusView: TextView
    private var activeTransport: BluetoothClassicSppTransport? = null
    private var removeTransportListener: (() -> Unit)? = null
    private var selectedDeviceAddress: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        selectedDeviceAddress = SelectedDeviceAddressState.restore(
            savedInstanceState?.getString(KEY_SELECTED_DEVICE_ADDRESS),
        )
        permissionController = BluetoothPermissionController(this)
        activeProfileManager = ActiveProfileManager(
            DeviceProfileRegistry(),
            SharedPreferencesActiveProfileIdStore(this),
        )
        activeProfile = activeProfileManager.activeProfile()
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

        connectionStatusView = TextView(this).apply {
            text = "連線狀態：Disconnected"
            textSize = 16f
            setPadding(0, 16, 0, 0)
        }
        content.addView(connectionStatusView)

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
    }

    companion object {
        private const val REQUEST_BLUETOOTH_PERMISSIONS = 1001
        private const val KEY_SELECTED_DEVICE_ADDRESS = "selectedDeviceAddress"
    }
}
