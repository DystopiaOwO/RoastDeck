package uk.dystopiaowo.artisanmobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
import uk.dystopiaowo.artisanmobile.profile.ChannelProfile
import uk.dystopiaowo.artisanmobile.profile.DeviceProfile
import uk.dystopiaowo.artisanmobile.profile.DeviceProfileHydrator
import uk.dystopiaowo.artisanmobile.profile.DeviceProfileRegistry
import uk.dystopiaowo.artisanmobile.profile.SharedPreferencesActiveProfileIdStore
import uk.dystopiaowo.artisanmobile.transport.AndroidBluetoothDeviceRepository
import uk.dystopiaowo.artisanmobile.transport.BluetoothAccessException
import uk.dystopiaowo.artisanmobile.transport.BluetoothClassicSppTransport
import uk.dystopiaowo.artisanmobile.transport.BluetoothDeviceRepository
import uk.dystopiaowo.artisanmobile.transport.BluetoothPermissionController
import uk.dystopiaowo.artisanmobile.transport.BluetoothSppTransportRegistry
import uk.dystopiaowo.artisanmobile.transport.SelectedDeviceAddressState
import uk.dystopiaowo.artisanmobile.transport.SppConnectionSnapshot
import uk.dystopiaowo.artisanmobile.transport.SppConnectionState
import uk.dystopiaowo.artisanmobile.ui.monitor.MonitorChannelUiState
import uk.dystopiaowo.artisanmobile.ui.monitor.MonitorConnectionUiState
import uk.dystopiaowo.artisanmobile.ui.monitor.MonitorDebugUiState
import uk.dystopiaowo.artisanmobile.ui.monitor.MonitorScreen
import uk.dystopiaowo.artisanmobile.ui.monitor.MonitorUiState
import uk.dystopiaowo.artisanmobile.ui.theme.ArtisanTheme
import uk.dystopiaowo.artisanmobile.ui.theme.SharedPreferencesThemeModeStore
import uk.dystopiaowo.artisanmobile.ui.theme.ThemeMode
import uk.dystopiaowo.artisanmobile.ui.theme.ThemeModeController

class MainActivity : ComponentActivity() {
    private val bluetoothPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        renderPermissionState()
    }

    private lateinit var permissionController: BluetoothPermissionController
    private lateinit var deviceRepository: BluetoothDeviceRepository
    private lateinit var activeProfileManager: ActiveProfileManager
    private lateinit var activeProfile: DeviceProfile
    private lateinit var themeModeController: ThemeModeController

    private var monitorState by mutableStateOf(MonitorUiState(profileName = ""))
    private var debugState by mutableStateOf(MonitorDebugUiState())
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
        themeModeController = ThemeModeController(SharedPreferencesThemeModeStore(this))
        deviceRepository = AndroidBluetoothDeviceRepository(this, permissionController)
        monitorState = MonitorUiState(
            profileName = activeProfile.displayName,
            selectedDeviceAddress = selectedDeviceAddress,
            channels = activeProfile.channels.mapIndexed(::initialChannelState),
            themeMode = themeModeController.currentMode(),
        )

        setContent {
            ArtisanTheme(mode = monitorState.themeMode) {
                MonitorScreen(
                    state = monitorState,
                    debug = debugState,
                    onConnect = ::connectDevice,
                    onDisconnect = ::disconnectDevice,
                    onReconnect = ::reconnectDevice,
                    onRequestBluetoothPermission = ::requestBluetoothPermissions,
                    onRefreshDevices = ::refreshDevices,
                    onChannelMapping = ::showChannelMappingNotice,
                    onDebugToggle = ::toggleDebugPanel,
                    onThemeModeSelected = ::selectThemeMode,
                )
            }
        }
        renderPermissionState()
    }

    override fun onResume() {
        super.onResume()
        if (::permissionController.isInitialized) {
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

    private fun selectThemeMode(mode: ThemeMode) {
        themeModeController.setMode(mode)
        monitorState = monitorState.copy(themeMode = mode)
    }

    private fun toggleDebugPanel() {
        monitorState = monitorState.copy(debugExpanded = !monitorState.debugExpanded)
    }

    private fun showChannelMappingNotice() {
        monitorState = monitorState.copy(
            notice = "Channel mapping：目前保留 Channel 1 / Channel 2，尚未指定 BT / ET",
        )
    }

    private fun requestBluetoothPermissions() {
        val missing = permissionController.missingRuntimePermissions()
        if (missing.isEmpty()) {
            renderPermissionState()
        } else {
            bluetoothPermissionLauncher.launch(missing)
        }
    }

    private fun renderPermissionState() {
        val missing = permissionController.missingRuntimePermissions()
        if (missing.isEmpty()) {
            monitorState = monitorState.copy(
                permissionMessage = "",
                canRequestBluetoothPermission = false,
            )
            refreshDevices()
        } else {
            stopPolling()
            monitorState = monitorState.copy(
                pairedDevices = emptyList(),
                permissionMessage = "需要 Android Bluetooth 權限才能列出已配對裝置",
                canRequestBluetoothPermission = true,
            )
        }
    }

    private fun refreshDevices() {
        try {
            showDevices(deviceRepository.listPairedDevices(activeProfile))
            monitorState = monitorState.copy(
                permissionMessage = "",
                canRequestBluetoothPermission = false,
                notice = "",
            )
        } catch (error: BluetoothAccessException) {
            showDevices(emptyList())
            monitorState = monitorState.copy(
                permissionMessage = "無法讀取 Bluetooth：${error.message}",
                canRequestBluetoothPermission = false,
            )
        }
    }

    private fun showDevices(devices: List<BluetoothDeviceInfo>) {
        monitorState = monitorState.copy(pairedDevices = devices)
        val restoredDevice = devices.firstOrNull { it.address == selectedDeviceAddress }
        if (restoredDevice != null) {
            bindTransport(restoredDevice)
        } else {
            selectedDevice = null
            selectedDeviceAddress = null
            debugState = debugState.copy(mac = "—")
            monitorState = monitorState.copy(
                selectedDeviceName = null,
                selectedDeviceAddress = null,
            )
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
        selectedDeviceAddress = device.address
        monitorState = monitorState.copy(
            selectedDeviceName = device.name,
            selectedDeviceAddress = device.address,
            notice = "",
        )
        debugState = debugState.copy(mac = device.address)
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
            SppConnectionState.DISCONNECTED -> MonitorConnectionUiState.DISCONNECTED
            SppConnectionState.CONNECTING -> MonitorConnectionUiState.CONNECTING
            SppConnectionState.CONNECTED -> MonitorConnectionUiState.CONNECTED
            SppConnectionState.ERROR -> MonitorConnectionUiState.ERROR
        }
        monitorState = monitorState.copy(
            connectionState = state,
            connectionDetail = snapshot.lastError,
        )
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
        val channels = activeProfile.channels.mapIndexed { index, channel ->
            val reading = sample.readings.firstOrNull { it.channelId == channel.id }
            channelStateFromReading(index, channel, reading)
        }
        monitorState = monitorState.copy(
            selectedDeviceName = device.name,
            selectedDeviceAddress = device.address,
            lastUpdate = DateFormat.getTimeInstance(DateFormat.MEDIUM).format(
                Date(sample.timestampMillis),
            ),
            channels = channels,
        )
        debugState = MonitorDebugUiState(
            mac = device.address,
            lastTxHex = sample.debug.lastTxHex ?: "—",
            lastRxHex = sample.debug.lastRxHex ?: "—",
            responseTime = sample.debug.responseTimeMs?.let { "$it ms" } ?: "—",
            crc = when (sample.debug.crcValid) {
                true -> "OK"
                false -> "FAIL"
                null -> "—"
            },
            lastError = sample.debug.lastError ?: "—",
        )
    }

    private fun initialChannelState(index: Int, channel: ChannelProfile): MonitorChannelUiState =
        MonitorChannelUiState(
            label = "Channel ${index + 1}",
            unit = channel.unit,
        )

    private fun channelStateFromReading(
        index: Int,
        channel: ChannelProfile,
        reading: ChannelReading?,
    ): MonitorChannelUiState = MonitorChannelUiState(
        label = "Channel ${index + 1}",
        rawValue = reading?.rawValue?.toString() ?: "—",
        value = reading?.scaledValue?.let { String.format(Locale.US, "%.1f", it) } ?: "—",
        unit = reading?.unit ?: channel.unit,
        error = reading?.error,
    )

    companion object {
        private const val KEY_SELECTED_DEVICE_ADDRESS = "selectedDeviceAddress"
        private const val PROFILE_DIRECTORY_NAME = "device-profiles"
    }
}
