package uk.dystopiaowo.artisanmobile

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.DocumentsContract
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModelProvider
import java.io.File
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.Executors
import uk.dystopiaowo.artisanmobile.domain.BluetoothDeviceInfo
import uk.dystopiaowo.artisanmobile.driver.ChannelReading
import uk.dystopiaowo.artisanmobile.driver.ModbusDeviceRepository
import uk.dystopiaowo.artisanmobile.driver.ModbusPollingSession
import uk.dystopiaowo.artisanmobile.driver.ModbusSample
import uk.dystopiaowo.artisanmobile.driver.ModbusSampleListener
import uk.dystopiaowo.artisanmobile.export.ArtisanAlogDocument
import uk.dystopiaowo.artisanmobile.export.ArtisanAlogExporter
import uk.dystopiaowo.artisanmobile.persistence.SQLiteRoastJournalRepository
import uk.dystopiaowo.artisanmobile.profile.ActiveProfileManager
import uk.dystopiaowo.artisanmobile.profile.ChannelProfile
import uk.dystopiaowo.artisanmobile.profile.ChannelSemanticStore
import uk.dystopiaowo.artisanmobile.profile.DeviceProfile
import uk.dystopiaowo.artisanmobile.profile.DeviceProfileFormatException
import uk.dystopiaowo.artisanmobile.profile.DeviceProfileHydrator
import uk.dystopiaowo.artisanmobile.profile.DeviceProfileImportException
import uk.dystopiaowo.artisanmobile.profile.DeviceProfileJsonCodec
import uk.dystopiaowo.artisanmobile.profile.DeviceProfileRevision
import uk.dystopiaowo.artisanmobile.profile.DeviceProfileSnapshotJson
import uk.dystopiaowo.artisanmobile.profile.BuiltInDeviceProfiles
import uk.dystopiaowo.artisanmobile.profile.DeviceProfileRegistry
import uk.dystopiaowo.artisanmobile.profile.ImportedDeviceProfile
import uk.dystopiaowo.artisanmobile.profile.LocalDeviceProfileImporter
import uk.dystopiaowo.artisanmobile.profile.ProfileLoadFailure
import uk.dystopiaowo.artisanmobile.profile.SharedPreferencesActiveProfileIdStore
import uk.dystopiaowo.artisanmobile.roast.RoastChannelReading
import uk.dystopiaowo.artisanmobile.roast.RoastChannelSemanticRole
import uk.dystopiaowo.artisanmobile.roast.ChargeTemperatureDropDetector
import uk.dystopiaowo.artisanmobile.roast.RoastDeviceSnapshot
import uk.dystopiaowo.artisanmobile.roast.RoastEvent
import uk.dystopiaowo.artisanmobile.roast.RoastEventStore
import uk.dystopiaowo.artisanmobile.roast.RoastEventTemperatureSnapshot
import uk.dystopiaowo.artisanmobile.roast.RoastEventType
import uk.dystopiaowo.artisanmobile.roast.RoastEventTypes
import uk.dystopiaowo.artisanmobile.roast.RoastJournalRepository
import uk.dystopiaowo.artisanmobile.roast.RoastCompletionRetryState
import uk.dystopiaowo.artisanmobile.roast.RoastPersistedSession
import uk.dystopiaowo.artisanmobile.roast.RoastProfileMetadata
import uk.dystopiaowo.artisanmobile.roast.RoastRateOfRiseCalculator
import uk.dystopiaowo.artisanmobile.roast.RoastRateOfRiseSeries
import uk.dystopiaowo.artisanmobile.roast.RoastSample
import uk.dystopiaowo.artisanmobile.roast.RoastSampleDebugSnapshot
import uk.dystopiaowo.artisanmobile.roast.RoastSession
import uk.dystopiaowo.artisanmobile.roast.RoastSessionChannelSnapshot
import uk.dystopiaowo.artisanmobile.roast.RoastSessionObserver
import uk.dystopiaowo.artisanmobile.roast.RoastSessionSnapshot
import uk.dystopiaowo.artisanmobile.roast.RoastSessionSample
import uk.dystopiaowo.artisanmobile.roast.RoastSessionStatus
import uk.dystopiaowo.artisanmobile.transport.AndroidBluetoothDeviceRepository
import uk.dystopiaowo.artisanmobile.transport.BluetoothAccessException
import uk.dystopiaowo.artisanmobile.transport.BluetoothClassicSppTransport
import uk.dystopiaowo.artisanmobile.transport.BluetoothDeviceRepository
import uk.dystopiaowo.artisanmobile.transport.BluetoothPermissionController
import uk.dystopiaowo.artisanmobile.transport.BluetoothSppTransportRegistry
import uk.dystopiaowo.artisanmobile.transport.SelectedDeviceAddressState
import uk.dystopiaowo.artisanmobile.transport.SppConnectionSnapshot
import uk.dystopiaowo.artisanmobile.transport.SppConnectionState
import uk.dystopiaowo.artisanmobile.ui.app.ArtisanAppScreen
import uk.dystopiaowo.artisanmobile.ui.app.HistoryDetailScreen
import uk.dystopiaowo.artisanmobile.ui.app.HistoryListScreen
import uk.dystopiaowo.artisanmobile.ui.app.HomeScreen
import uk.dystopiaowo.artisanmobile.ui.app.RoastCompleteScreen
import uk.dystopiaowo.artisanmobile.ui.app.RoastPrepScreen
import uk.dystopiaowo.artisanmobile.ui.app.RoastWorkspaceScreen
import uk.dystopiaowo.artisanmobile.ui.app.chartDefinitions
import uk.dystopiaowo.artisanmobile.ui.components.ArtisanStatusKind
import uk.dystopiaowo.artisanmobile.ui.monitor.DeviceChannelMappingUiState
import uk.dystopiaowo.artisanmobile.ui.monitor.DeviceMonitorScreen
import uk.dystopiaowo.artisanmobile.ui.monitor.MonitorChannelUiState
import uk.dystopiaowo.artisanmobile.ui.monitor.MonitorConnectionUiState
import uk.dystopiaowo.artisanmobile.ui.monitor.MonitorDebugUiState
import uk.dystopiaowo.artisanmobile.ui.monitor.MonitorUiState
import uk.dystopiaowo.artisanmobile.ui.profile.ProfileFailureUiState
import uk.dystopiaowo.artisanmobile.ui.profile.ProfileOptionUiState
import uk.dystopiaowo.artisanmobile.ui.profile.ProfileScreen
import uk.dystopiaowo.artisanmobile.ui.profile.ProfileUiState
import uk.dystopiaowo.artisanmobile.ui.roast.RoastChartChannelDefinition
import uk.dystopiaowo.artisanmobile.ui.roast.RoastSessionViewModel
import uk.dystopiaowo.artisanmobile.ui.theme.ArtisanTheme
import uk.dystopiaowo.artisanmobile.ui.theme.SharedPreferencesThemeModeStore
import uk.dystopiaowo.artisanmobile.ui.theme.ThemeMode
import uk.dystopiaowo.artisanmobile.ui.theme.ThemeModeController

/**
 * ART-20 product shell. Each Compose surface receives presentation/domain data;
 * SQLite and Bluetooth implementations remain behind repository/coordinator
 * methods in this Activity.
 */
class ArtisanAppActivity : ComponentActivity() {
    private val bluetoothPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { renderPermissionState() }

    private val profileFileLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> uri?.let(::importProfile) }

    private val localSaveLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument(ArtisanAlogDocument.MIME_TYPE),
    ) { uri ->
        val document = pendingExport
        if (uri == null || document == null) {
            showExportNotice("已取消本機保存")
        } else {
            writeDocument(uri, document)
        }
        pendingExport = null
    }

    private val driveFolderLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        val document = pendingExport
        if (uri == null || document == null) {
            showExportNotice("未選擇保存資料夾")
            pendingExport = null
            return@registerForActivityResult
        }
        runCatching {
            contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
            drivePreferences.edit().putString(KEY_DRIVE_TREE_URI, uri.toString()).apply()
        }
        saveDocumentToTree(uri, document)
        pendingExport = null
    }

    private val backgroundExecutor = Executors.newSingleThreadExecutor()

    private lateinit var permissionController: BluetoothPermissionController
    private lateinit var deviceRepository: BluetoothDeviceRepository
    private lateinit var activeProfileManager: ActiveProfileManager
    private lateinit var profileRegistry: DeviceProfileRegistry
    private lateinit var profileImporter: LocalDeviceProfileImporter
    private lateinit var activeProfile: DeviceProfile
    private lateinit var channelSemanticStore: ChannelSemanticStore
    private lateinit var themeModeController: ThemeModeController
    private lateinit var journalRepository: RoastJournalRepository
    private lateinit var roastSessionViewModel: RoastSessionViewModel

    private var screen by mutableStateOf(ArtisanAppScreen.HOME)
    private var monitorState by mutableStateOf(MonitorUiState(profileName = ""))
    private var debugState by mutableStateOf(MonitorDebugUiState())
    private var profileState by mutableStateOf(ProfileUiState(activeProfileName = "", activeProfileId = ""))
    private var roastSessionState by mutableStateOf(RoastSessionSnapshot(status = RoastSessionStatus.IDLE))
    private var eventsState by mutableStateOf<List<RoastEvent>>(emptyList())
    private var prepBeanName by mutableStateOf("")
    private var customEventName by mutableStateOf("")
    private var recoveryNotice by mutableStateOf<String?>(null)
    private var persistenceNotice by mutableStateOf<String?>(null)
    private var finishNotice by mutableStateOf<String?>(null)
    private var exportNotice by mutableStateOf<String?>(null)
    private var historySessions by mutableStateOf<List<RoastPersistedSession>>(emptyList())
    private var historyLoading by mutableStateOf(false)
    private var historyError by mutableStateOf<String?>(null)
    private var historyDetail by mutableStateOf<RoastPersistedSession?>(null)
    private var completedSession by mutableStateOf<RoastPersistedSession?>(null)
    private var chargeTemperatureDropDetector: ChargeTemperatureDropDetector? = null
    private var finishInProgress by mutableStateOf(false)

    private var profileHydrationFailures: List<ProfileLoadFailure> = emptyList()
    private var profileHydrationFallbackFromId: String? = null
    private var activeSessionContext: RoastPersistedSession? = null
    private var runningProfileSnapshot: DeviceProfile? = null
    private var eventStore = RoastEventStore()
    private var removeRoastSessionObserver: AutoCloseable? = null
    private var activeTransport: BluetoothClassicSppTransport? = null
    private var removeTransportListener: (() -> Unit)? = null
    private var selectedDeviceAddress: String? = null
    private var selectedDevice: BluetoothDeviceInfo? = null
    private var pollingSession: ModbusPollingSession? = null
    private var pendingExport: ArtisanAlogDocument? = null
    private val completionRetryState = RoastCompletionRetryState()

    private val drivePreferences by lazy {
        getSharedPreferences("alog-export-destination", MODE_PRIVATE)
    }

    private val roastPreferences by lazy {
        getSharedPreferences("roast-settings", MODE_PRIVATE)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        screen = savedInstanceState?.getString(KEY_SCREEN)
            ?.let { value -> runCatching { ArtisanAppScreen.valueOf(value) }.getOrNull() }
            ?.takeUnless { it == ArtisanAppScreen.ROAST_COMPLETE || it == ArtisanAppScreen.HISTORY_DETAIL }
            ?: ArtisanAppScreen.HOME
        prepBeanName = savedInstanceState?.getString(KEY_PREP_BEAN_NAME).orEmpty()
        customEventName = savedInstanceState?.getString(KEY_CUSTOM_EVENT_NAME).orEmpty()
        roastSessionViewModel = ViewModelProvider(this)[RoastSessionViewModel::class.java]
        bindRoastSessionObserver()

        selectedDeviceAddress = SelectedDeviceAddressState.restore(
            savedInstanceState?.getString(KEY_SELECTED_DEVICE_ADDRESS),
        )
        permissionController = BluetoothPermissionController(this)
        profileRegistry = DeviceProfileRegistry(BuiltInDeviceProfiles.OLOMO)
        activeProfileManager = ActiveProfileManager(
            profileRegistry,
            SharedPreferencesActiveProfileIdStore(this),
        )
        val hydration = DeviceProfileHydrator(
            registry = profileRegistry,
            activeProfileManager = activeProfileManager,
        ).hydrateDirectory(filesDir.resolve(PROFILE_DIRECTORY_NAME))
        activeProfile = hydration.activeProfile
        profileHydrationFailures = hydration.failures
        profileHydrationFallbackFromId = hydration.fallbackFromProfileId
        profileImporter = LocalDeviceProfileImporter()
        channelSemanticStore = ChannelSemanticStore(this)
        themeModeController = ThemeModeController(SharedPreferencesThemeModeStore(this))
        deviceRepository = AndroidBluetoothDeviceRepository(this, permissionController)
        journalRepository = SQLiteRoastJournalRepository(this)

        monitorState = MonitorUiState(
            profileName = activeProfile.displayName,
            selectedDeviceAddress = selectedDeviceAddress,
            channels = activeProfile.channels.mapIndexed(::initialChannelState),
            themeMode = themeModeController.currentMode(),
        )
        profileState = profileStateFor(
            notice = hydration.fallbackFromProfileId?.let(::profileFallbackNotice),
            noticeKind = if (hydration.fallbackFromProfileId != null) ArtisanStatusKind.WARNING else ArtisanStatusKind.INFO,
        )

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = navigateBack()
        })

        setContent {
            ArtisanTheme(mode = monitorState.themeMode) {
                renderCurrentScreen()
            }
        }

        renderPermissionState()
        restoreRunningSession()
        if (screen == ArtisanAppScreen.HISTORY_LIST) loadHistory()
    }

    @androidx.compose.runtime.Composable
    private fun renderCurrentScreen() {
        when (screen) {
            ArtisanAppScreen.HOME -> HomeScreen(
                session = roastSessionState,
                activeProfileName = effectiveProfile().displayName,
                deviceName = selectedDevice?.name ?: activeSessionContext?.device?.name,
                recoveryNotice = recoveryNotice ?: persistenceNotice,
                connectionState = monitorState.connectionState,
                onRoast = ::openRoastFlow,
                onDeviceMonitor = { screen = ArtisanAppScreen.DEVICE_MONITOR },
                onHistory = ::openHistory,
                onSettings = ::openSettings,
            )

            ArtisanAppScreen.DEVICE_MONITOR -> DeviceMonitorScreen(
                state = monitorState,
                debug = debugState,
                mappings = deviceMappingStates(),
                onBack = { screen = ArtisanAppScreen.HOME },
                onConnect = ::connectDevice,
                onDisconnect = ::disconnectDevice,
                onReconnect = ::reconnectDevice,
                onRequestBluetoothPermission = ::requestBluetoothPermissions,
                onRefreshDevices = ::refreshDevices,
                onProfileManagement = ::openSettings,
                onRoleSelected = ::selectChannelRole,
                onDebugToggle = ::toggleDebugPanel,
            )

            ArtisanAppScreen.ROAST_PREP -> RoastPrepScreen(
                beanName = prepBeanName,
                monitor = monitorState,
                onBeanNameChanged = { prepBeanName = it },
                onBack = { screen = ArtisanAppScreen.HOME },
                onDeviceMonitor = { screen = ArtisanAppScreen.DEVICE_MONITOR },
                onStart = ::beginRoast,
            )

            ArtisanAppScreen.ROAST_WORKSPACE -> RoastWorkspaceScreen(
                session = roastSessionState,
                chartChannels = currentChartChannels(),
                rates = currentRates(),
                events = eventsState,
                connectionState = monitorState.connectionState,
                chargeDetectionMessage = chargeDetectionMessage(),
                persistenceNotice = finishNotice ?: persistenceNotice,
                customEventName = customEventName,
                onCustomEventNameChanged = { customEventName = it },
                onBackToHome = { screen = ArtisanAppScreen.HOME },
                onCharge = { addRoastEvent(RoastEventTypes.CHARGE) },
                onFirstCrackStart = { addRoastEvent(RoastEventTypes.FIRST_CRACK_START) },
                onFirstCrackEnd = { addRoastEvent(RoastEventTypes.FIRST_CRACK_END) },
                onSecondCrackStart = { addRoastEvent(RoastEventTypes.SECOND_CRACK_START) },
                onCustomEvent = ::addCustomRoastEvent,
                onStop = ::finishRoast,
                stopEnabled = !finishInProgress &&
                    (completionRetryState.isPending || roastSessionState.status == RoastSessionStatus.RUNNING),
                stopLabel = when {
                    finishInProgress -> "保存中"
                    completionRetryState.isPending -> "重試保存"
                    finishNotice != null -> "重試出豆"
                    else -> "出豆並結束"
                },
            )

            ArtisanAppScreen.ROAST_COMPLETE -> completedSession?.let { session ->
                RoastCompleteScreen(
                    session = session,
                    chartChannels = chartDefinitions(session),
                    exportNotice = exportNotice ?: persistenceNotice,
                    onBackHome = { screen = ArtisanAppScreen.HOME },
                    onSaveLocal = ::exportToLocal,
                    onSaveDrive = ::exportToDrive,
                    onShare = ::shareAlog,
                )
            } ?: HomeScreen(
                session = roastSessionState,
                activeProfileName = activeProfile.displayName,
                deviceName = selectedDevice?.name,
                recoveryNotice = "完成資料載入中",
                connectionState = monitorState.connectionState,
                onRoast = ::openRoastFlow,
                onDeviceMonitor = { screen = ArtisanAppScreen.DEVICE_MONITOR },
                onHistory = ::openHistory,
                onSettings = ::openSettings,
            )

            ArtisanAppScreen.HISTORY_LIST -> HistoryListScreen(
                sessions = historySessions,
                loading = historyLoading,
                errorMessage = historyError,
                onBack = { screen = ArtisanAppScreen.HOME },
                onReload = ::loadHistory,
                onOpen = ::openHistoryDetail,
            )

            ArtisanAppScreen.HISTORY_DETAIL -> historyDetail?.let { session ->
                HistoryDetailScreen(
                    session = session,
                    chartChannels = chartDefinitions(session),
                    rates = calculateRates(session),
                    exportNotice = exportNotice,
                    onBack = { screen = ArtisanAppScreen.HISTORY_LIST },
                    onSaveLocal = ::exportToLocal,
                    onSaveDrive = ::exportToDrive,
                    onShare = ::shareAlog,
                )
            } ?: HistoryListScreen(
                sessions = historySessions,
                loading = historyLoading,
                errorMessage = historyError,
                onBack = { screen = ArtisanAppScreen.HOME },
                onReload = ::loadHistory,
                onOpen = ::openHistoryDetail,
            )

            ArtisanAppScreen.SETTINGS -> ProfileScreen(
                state = profileState,
                onBackToMonitor = { screen = ArtisanAppScreen.HOME },
                onImportProfile = ::requestProfileImport,
                onSelectProfile = ::selectProfile,
                onDryEndTemperatureChanged = ::updateDryEndTemperature,
                onThemeModeSelected = ::selectThemeMode,
                backLabel = "返回主選單",
            )
        }
    }

    override fun onResume() {
        super.onResume()
        if (::permissionController.isInitialized) renderPermissionState()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString(KEY_SELECTED_DEVICE_ADDRESS, selectedDeviceAddress)
        outState.putString(KEY_SCREEN, screen.name)
        outState.putString(KEY_PREP_BEAN_NAME, prepBeanName)
        outState.putString(KEY_CUSTOM_EVENT_NAME, customEventName)
        super.onSaveInstanceState(outState)
    }

    override fun onDestroy() {
        stopPolling()
        removeTransportListener?.invoke()
        removeTransportListener = null
        removeRoastSessionObserver?.close()
        removeRoastSessionObserver = null
        if (isFinishing) activeTransport?.disconnect()
        backgroundExecutor.shutdownNow()
        super.onDestroy()
    }

    private fun navigateBack() {
        screen = when (screen) {
            ArtisanAppScreen.HOME -> {
                finish()
                return
            }
            ArtisanAppScreen.HISTORY_DETAIL -> ArtisanAppScreen.HISTORY_LIST
            ArtisanAppScreen.ROAST_WORKSPACE -> ArtisanAppScreen.HOME
            else -> ArtisanAppScreen.HOME
        }
    }

    private fun openRoastFlow() {
        exportNotice = null
        if (roastSessionState.status == RoastSessionStatus.RUNNING) {
            screen = ArtisanAppScreen.ROAST_WORKSPACE
        } else {
            prepBeanName = ""
            screen = ArtisanAppScreen.ROAST_PREP
        }
    }

    private fun openHistory() {
        historyDetail = null
        screen = ArtisanAppScreen.HISTORY_LIST
        loadHistory()
    }

    private fun openSettings() {
        profileState = profileStateFor(
            notice = profileState.notice,
            noticeKind = profileState.noticeKind,
            importing = profileState.importing,
        )
        screen = ArtisanAppScreen.SETTINGS
    }

    private fun beginRoast() {
        val beanName = prepBeanName.trim()
        if (beanName.isBlank()) {
            persistenceNotice = "請輸入豆子名稱"
            return
        }
        if (roastSessionState.status == RoastSessionStatus.RUNNING) {
            screen = ArtisanAppScreen.ROAST_WORKSPACE
            return
        }

        val profile = activeProfile
        val sessionId = UUID.randomUUID().toString()
        val candidate = RoastSession().start(
            profile = RoastProfileMetadata(
                profileId = profile.id,
                profileVersion = DeviceProfileRevision.fingerprint(profile),
            ),
            startTimeMillis = System.currentTimeMillis(),
            sessionId = sessionId,
            beanName = beanName,
        )
        val channels = sessionChannelSnapshots(profile)
        val persisted = RoastPersistedSession(
            sessionId = sessionId,
            beanName = beanName,
            snapshot = candidate,
            device = RoastDeviceSnapshot(selectedDevice?.name, selectedDevice?.address),
            profileSnapshotJson = DeviceProfileSnapshotJson.encode(profile),
            channels = channels,
        )
        persistenceNotice = "正在建立本機烘焙紀錄…"
        backgroundExecutor.execute {
            val result = journalRepository.begin(persisted)
            runOnUiThread {
                if (!result.saved) {
                    persistenceNotice = "無法建立本機烘焙紀錄：${result.errorMessage}"
                    return@runOnUiThread
                }
                val session = roastSessionViewModel.newSession()
                session.restore(candidate)
                bindRoastSessionObserver()
                eventStore = RoastEventStore()
                eventsState = emptyList()
                activeSessionContext = persisted
                runningProfileSnapshot = profile
                chargeTemperatureDropDetector = chargeDetectorFor(channels)
                completedSession = null
                completionRetryState.markCompleted()
                recoveryNotice = null
                persistenceNotice = null
                finishNotice = null
                customEventName = ""
                monitorState = monitorState.copy(profileName = profile.displayName)
                screen = ArtisanAppScreen.ROAST_WORKSPACE
            }
        }
    }

    private fun finishRoast() {
        if (finishInProgress) return
        val coordinator = RoastFinishCoordinator(
            session = roastSession,
            events = eventStore,
            repository = journalRepository,
            retryState = completionRetryState,
            executeInBackground = { task -> backgroundExecutor.execute(task) },
            executeOnMain = { task -> runOnUiThread(task) },
        )
        coordinator.finish(
            timestampMillis = System.currentTimeMillis(),
            temperatureSnapshot = latestTemperatureSnapshot(),
            onEventsChanged = { eventsState = it },
            onStateChanged = { state ->
                when (state) {
                    RoastFinishState.Saving -> {
                        finishInProgress = true
                        finishNotice = "正在完成本機烘焙紀錄…"
                    }
                    is RoastFinishState.Failed -> {
                        finishInProgress = false
                        if (roastSession.snapshot().status == RoastSessionStatus.STOPPED) {
                            chargeTemperatureDropDetector = null
                        }
                        finishNotice = state.message
                        screen = ArtisanAppScreen.ROAST_WORKSPACE
                    }
                    is RoastFinishState.Completed -> {
                        finishInProgress = false
                        chargeTemperatureDropDetector = null
                        completedSession = state.session
                        activeSessionContext = state.session
                        runningProfileSnapshot = null
                        persistenceNotice = null
                        finishNotice = null
                        recoveryNotice = null
                        screen = ArtisanAppScreen.ROAST_COMPLETE
                    }
                }
            }
        )
    }

    private fun bindRoastSessionObserver() {
        removeRoastSessionObserver?.close()
        roastSessionState = roastSession.snapshot()
        removeRoastSessionObserver = roastSession.observe(RoastSessionObserver { snapshot ->
            runOnUiThread { roastSessionState = snapshot }
        })
    }

    private fun restoreRunningSession() {
        backgroundExecutor.execute {
            val persisted = runCatching { journalRepository.loadRunning() }.getOrNull() ?: return@execute
            val persistedProfile = runCatching { DeviceProfileJsonCodec.parse(persisted.profileSnapshotJson) }.getOrNull()
            runOnUiThread {
                val wasIdle = roastSession.snapshot().status == RoastSessionStatus.IDLE
                if (wasIdle) {
                    roastSession.restore(persisted.snapshot)
                    bindRoastSessionObserver()
                } else if (roastSession.snapshot().sessionId != persisted.sessionId) {
                    persistenceNotice = "偵測到另一筆未完成烘焙：${persisted.beanName}"
                    return@runOnUiThread
                }
                eventStore = RoastEventStore().also { it.restore(persisted.events) }
                eventsState = persisted.events
                completionRetryState.markCompleted()
                activeSessionContext = persisted
                chargeTemperatureDropDetector = if (
                    eventsState.any { it.type.id == RoastEventTypes.CHARGE.id }
                ) {
                    null
                } else {
                    chargeDetectorFor(persisted.channels)
                }
                val pendingChargeSample = chargeTemperatureDropDetector?.let { detector ->
                    persisted.snapshot.samples.firstNotNullOfOrNull(detector::observe)
                }
                runningProfileSnapshot = persistedProfile
                selectedDeviceAddress = selectedDeviceAddress ?: persisted.device.address
                recoveryNotice = if (wasIdle) "已恢復未完成烘焙：${persisted.beanName}" else null
                persistedProfile?.let { profile ->
                    monitorState = monitorState.copy(
                        profileName = profile.displayName,
                        channels = profile.channels.mapIndexed(::initialChannelState),
                    )
                }
                refreshDevices()
                pendingChargeSample?.let { sample ->
                    addRoastEvent(
                        type = RoastEventTypes.CHARGE,
                        timestampMillis = sample.timestampMillis,
                        temperatureSnapshot = temperatureSnapshot(sample),
                    )
                }
            }
        }
    }

    private fun addRoastEvent(
        type: RoastEventType,
        note: String? = null,
        timestampMillis: Long = System.currentTimeMillis(),
        temperatureSnapshot: RoastEventTemperatureSnapshot? = latestTemperatureSnapshot(),
    ) {
        if (roastSessionState.status != RoastSessionStatus.RUNNING) return
        try {
            val event = eventStore.addEvent(
                session = roastSessionState,
                type = type,
                timestampMillis = timestampMillis,
                temperatureSnapshot = temperatureSnapshot,
                note = note,
            )
            eventsState = eventStore.snapshot()
            val sessionId = requireNotNull(roastSessionState.sessionId)
            backgroundExecutor.execute {
                val result = journalRepository.upsertEvent(sessionId, event)
                if (!result.saved) {
                    runOnUiThread { persistenceNotice = "事件已記錄，但本機保存失敗：${result.errorMessage}" }
                }
            }
        } catch (error: Exception) {
            persistenceNotice = "無法加入事件：${error.message}"
        }
    }

    private fun maybeMarkCharge(sample: RoastSessionSample) {
        if (eventsState.any { it.type.id == RoastEventTypes.CHARGE.id }) {
            chargeTemperatureDropDetector = null
            return
        }
        val firstCrossing = chargeTemperatureDropDetector?.observe(sample) ?: return
        addRoastEvent(
            type = RoastEventTypes.CHARGE,
            timestampMillis = firstCrossing.timestampMillis,
            temperatureSnapshot = temperatureSnapshot(firstCrossing),
        )
    }

    private fun chargeDetectorFor(channels: List<RoastSessionChannelSnapshot>) =
        channels.firstOrNull { it.semanticRole == RoastChannelSemanticRole.BT }
            ?.channelId
            ?.let(::ChargeTemperatureDropDetector)

    private fun chargeDetectionMessage(): String {
        if (eventsState.any { it.type.id == RoastEventTypes.CHARGE.id }) return "已記錄入豆事件"
        if (chargeTemperatureDropDetector == null) return "BT 通道未設定，無法自動標記入豆"
        val highWatermark = chargeTemperatureDropDetector?.highWatermark()
            ?.let { "目前 BT 高點 ${String.format(Locale.US, "%.1f", it)}°C；" }
            .orEmpty()
        return "等待入豆：${highWatermark}BT 自高點下降 5°C，連續 2 筆確認"
    }

    private fun temperatureSnapshot(sample: RoastSessionSample): RoastEventTemperatureSnapshot? {
        val values = sample.readings
            .filter { it.error == null && it.value != null }
            .associate { it.channelId to requireNotNull(it.value) }
        return values.takeIf { it.isNotEmpty() }?.let(::RoastEventTemperatureSnapshot)
    }

    private fun addCustomRoastEvent() {
        val label = customEventName.trim()
        if (label.isBlank()) return
        addRoastEvent(RoastEventTypes.custom(UUID.randomUUID().toString(), label))
        customEventName = ""
    }

    private fun latestTemperatureSnapshot(): RoastEventTemperatureSnapshot? {
        val values = roastSessionState.latestSample?.readings
            ?.filter { it.error == null && it.value != null }
            ?.associate { it.channelId to requireNotNull(it.value) }
            .orEmpty()
        return values.takeIf { it.isNotEmpty() }?.let(::RoastEventTemperatureSnapshot)
    }

    private fun loadHistory() {
        historyLoading = true
        historyError = null
        backgroundExecutor.execute {
            try {
                val records = journalRepository.listCompleted()
                runOnUiThread {
                    historySessions = records
                    historyLoading = false
                }
            } catch (error: Exception) {
                runOnUiThread {
                    historyLoading = false
                    historyError = error.message ?: "無法讀取烘焙歷史"
                }
            }
        }
    }

    private fun openHistoryDetail(sessionId: String) {
        historyLoading = true
        backgroundExecutor.execute {
            val record = runCatching { journalRepository.load(sessionId) }.getOrNull()
            runOnUiThread {
                historyLoading = false
                if (record == null) {
                    historyError = "找不到這筆烘焙歷史"
                } else {
                    historyDetail = record
                    exportNotice = null
                    screen = ArtisanAppScreen.HISTORY_DETAIL
                }
            }
        }
    }

    private fun currentChartChannels(): List<RoastChartChannelDefinition> =
        activeSessionContext?.let(::chartDefinitions).orEmpty()

    private fun currentRates(): List<RoastRateOfRiseSeries> {
        val ids = currentChartChannels().map { it.channelId }
        return if (ids.isEmpty()) emptyList() else RoastRateOfRiseCalculator.calculate(roastSessionState, ids)
    }

    private fun calculateRates(session: RoastPersistedSession): List<RoastRateOfRiseSeries> {
        val ids = chartDefinitions(session).map { it.channelId }
        return if (ids.isEmpty()) emptyList() else RoastRateOfRiseCalculator.calculate(session.snapshot, ids)
    }

    private fun sessionChannelSnapshots(profile: DeviceProfile): List<RoastSessionChannelSnapshot> {
        val roles = channelSemanticStore.snapshot(profile)
        val hasSemantic = roles.values.any { it == RoastChannelSemanticRole.ET || it == RoastChannelSemanticRole.BT }
        return profile.channels.mapIndexed { index, channel ->
            val role = roles[channel.id] ?: RoastChannelSemanticRole.OTHER
            RoastSessionChannelSnapshot(
                channelId = channel.id,
                unit = channel.unit,
                semanticRole = role,
                primary = role != RoastChannelSemanticRole.OTHER || (!hasSemantic && index < 2),
                ordinal = index,
            )
        }
    }

    private fun deviceMappingStates(): List<DeviceChannelMappingUiState> = effectiveProfile().channels.mapIndexed { index, channel ->
        DeviceChannelMappingUiState(
            channelId = channel.id,
            label = channelDisplayLabel(effectiveProfile(), channel, index),
            role = channelSemanticStore.role(effectiveProfile(), channel.id),
        )
    }

    private fun selectChannelRole(channelId: String, role: RoastChannelSemanticRole) {
        val profile = effectiveProfile()
        channelSemanticStore.setRole(profile, channelId, role)
        monitorState = monitorState.copy(
            channels = monitorState.channels.mapIndexed { index, channel ->
                val profileChannel = profile.channels.getOrNull(index)
                if (profileChannel == null) channel else channel.copy(
                    label = channelDisplayLabel(profile, profileChannel, index),
                )
            },
            notice = if (roastSessionState.status == RoastSessionStatus.RUNNING) {
                "已更新下一次烘焙的通道對應；目前烘焙維持原設定"
            } else {
                "通道對應已更新"
            },
        )
    }

    private fun effectiveProfile(): DeviceProfile =
        if (roastSessionState.status == RoastSessionStatus.RUNNING) runningProfileSnapshot ?: activeProfile else activeProfile

    private fun selectThemeMode(mode: ThemeMode) {
        themeModeController.setMode(mode)
        monitorState = monitorState.copy(themeMode = mode)
        profileState = profileState.copy(themeMode = mode)
    }

    private fun requestProfileImport() {
        if (!profileState.importing) profileFileLauncher.launch(arrayOf("application/json", "text/plain"))
    }

    private fun importProfile(uri: Uri) {
        val existingProfileIds = profileRegistry.all().map(DeviceProfile::id).toSet()
        profileState = profileState.copy(importing = true, notice = null)
        backgroundExecutor.execute {
            try {
                val input = contentResolver.openInputStream(uri)
                    ?: throw DeviceProfileImportException("無法讀取選取的 Profile 檔案")
                val json = input.bufferedReader(Charsets.UTF_8).use { it.readText() }
                val imported = profileImporter.importJson(
                    json = json,
                    directory = filesDir.resolve(PROFILE_DIRECTORY_NAME),
                    existingProfileIds = existingProfileIds,
                )
                runOnUiThread { finishProfileImport(imported) }
            } catch (error: Exception) {
                runOnUiThread {
                    profileState = profileState.copy(
                        importing = false,
                        notice = profileErrorMessage(error),
                        noticeKind = ArtisanStatusKind.ERROR,
                    )
                }
            }
        }
    }

    private fun finishProfileImport(imported: ImportedDeviceProfile) {
        try {
            check(roastSessionState.status != RoastSessionStatus.RUNNING) {
                "請先停止烘焙，再切換或匯入設定檔"
            }
            if (profileRegistry.find(imported.profile.id) != null) {
                throw DeviceProfileImportException("設定檔 ID「${imported.profile.id}」已存在，無法重複匯入")
            }
            activeProfile = activeProfileManager.registerAndActivate(imported.profile)
            resetDeviceSession()
            monitorState = monitorStateForActiveProfile()
            profileState = profileStateFor("已匯入並切換至 ${activeProfile.displayName}", ArtisanStatusKind.CONNECTED)
            renderPermissionState()
        } catch (error: Exception) {
            imported.file.delete()
            profileState = profileState.copy(
                importing = false,
                notice = profileErrorMessage(error),
                noticeKind = ArtisanStatusKind.ERROR,
            )
        }
    }

    private fun selectProfile(profileId: String) {
        if (profileId == activeProfile.id) return
        try {
            check(roastSessionState.status != RoastSessionStatus.RUNNING) {
                "請先停止烘焙，再切換設定檔"
            }
            activeProfile = activeProfileManager.selectProfile(profileId)
            resetDeviceSession()
            monitorState = monitorStateForActiveProfile()
            profileState = profileStateFor("已切換至 ${activeProfile.displayName}", ArtisanStatusKind.CONNECTED)
            renderPermissionState()
        } catch (error: Exception) {
            profileState = profileState.copy(
                notice = profileErrorMessage(error),
                noticeKind = ArtisanStatusKind.ERROR,
            )
        }
    }

    private fun resetDeviceSession() {
        stopPolling()
        removeTransportListener?.invoke()
        removeTransportListener = null
        activeTransport?.disconnect()
        activeTransport = null
        selectedDevice = null
        selectedDeviceAddress = null
        debugState = MonitorDebugUiState()
    }

    private fun profileStateFor(
        notice: String? = profileHydrationFallbackFromId?.let(::profileFallbackNotice),
        noticeKind: ArtisanStatusKind = ArtisanStatusKind.INFO,
        importing: Boolean = false,
    ): ProfileUiState = ProfileUiState(
        activeProfileName = activeProfile.displayName,
        activeProfileId = activeProfile.id,
        dryEndTemperatureC = roastPreferences.getString(dryEndTemperatureKey(activeProfile.id), "").orEmpty(),
        profiles = profileRegistry.all().map { profile ->
            ProfileOptionUiState(profile.displayName, profile.id, profile.id == activeProfile.id)
        },
        failures = profileHydrationFailures.map { ProfileFailureUiState(it.source, it.error) },
        importing = importing,
        notice = notice,
        noticeKind = noticeKind,
        themeMode = monitorState.themeMode,
    )

    private fun updateDryEndTemperature(value: String) {
        profileState = profileState.copy(dryEndTemperatureC = value)
        roastPreferences.edit()
            .putString(dryEndTemperatureKey(activeProfile.id), value.trim())
            .apply()
    }

    private fun dryEndTemperatureKey(profileId: String): String =
        "dryEndTemperatureC:$profileId"

    private fun profileFallbackNotice(profileId: String): String =
        "原設定檔「$profileId」不存在或失效，已改用內建 OLOMO"

    private fun profileErrorMessage(error: Throwable): String = when (error) {
        is DeviceProfileFormatException -> "設定檔格式錯誤：${error.message}"
        is DeviceProfileImportException -> error.message ?: "設定檔匯入失敗"
        else -> "設定檔匯入失敗：${error.message ?: error::class.simpleName}"
    }

    private fun monitorStateForActiveProfile(): MonitorUiState = MonitorUiState(
        profileName = activeProfile.displayName,
        channels = activeProfile.channels.mapIndexed(::initialChannelState),
        themeMode = monitorState.themeMode,
    )

    private fun toggleDebugPanel() {
        monitorState = monitorState.copy(debugExpanded = !monitorState.debugExpanded)
    }

    private fun requestBluetoothPermissions() {
        val missing = permissionController.missingRuntimePermissions()
        if (missing.isEmpty()) renderPermissionState() else bluetoothPermissionLauncher.launch(missing)
    }

    private fun renderPermissionState() {
        val missing = permissionController.missingRuntimePermissions()
        if (missing.isEmpty()) {
            monitorState = monitorState.copy(permissionMessage = "", canRequestBluetoothPermission = false)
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
            showDevices(deviceRepository.listPairedDevices(effectiveProfile()))
            monitorState = monitorState.copy(
                profileName = effectiveProfile().displayName,
                permissionMessage = "",
                canRequestBluetoothPermission = false,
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
            if (roastSessionState.status != RoastSessionStatus.RUNNING) selectedDeviceAddress = null
            debugState = debugState.copy(mac = "—")
            monitorState = monitorState.copy(
                selectedDeviceName = null,
                selectedDeviceAddress = selectedDeviceAddress,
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
        val profile = effectiveProfile()
        val transport = BluetoothSppTransportRegistry.getOrCreate(this, profile, device)
        selectedDevice = device
        selectedDeviceAddress = device.address
        monitorState = monitorState.copy(
            profileName = profile.displayName,
            selectedDeviceName = device.name,
            selectedDeviceAddress = device.address,
        )
        debugState = debugState.copy(mac = device.address)
        if (activeTransport === transport) {
            renderConnectionState(transport.snapshot())
            return
        }
        stopPolling()
        removeTransportListener?.invoke()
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
        monitorState = monitorState.copy(connectionState = state, connectionDetail = snapshot.lastError)
        if (snapshot.state == SppConnectionState.CONNECTED) {
            selectedDevice?.let(::startPolling)
        } else {
            stopPolling()
        }
    }

    private fun startPolling(device: BluetoothDeviceInfo) {
        if (pollingSession != null) return
        val transport = activeTransport ?: return
        val repository = ModbusDeviceRepository(
            profile = effectiveProfile(),
            transport = transport,
            timeSource = { System.currentTimeMillis() },
        )
        pollingSession = ModbusPollingSession(repository).also { session ->
            session.start(ModbusSampleListener { sample -> runOnUiThread { renderSample(sample, device) } })
        }
    }

    private fun stopPolling() {
        pollingSession?.close()
        pollingSession = null
    }

    private fun renderSample(sample: ModbusSample, device: BluetoothDeviceInfo) {
        val profile = effectiveProfile()
        val channels = profile.channels.mapIndexed { index, channel ->
            val reading = sample.readings.firstOrNull { it.channelId == channel.id }
            channelStateFromReading(profile, index, channel, reading)
        }
        monitorState = monitorState.copy(
            profileName = profile.displayName,
            selectedDeviceName = device.name,
            selectedDeviceAddress = device.address,
            lastUpdate = DateFormat.getTimeInstance(DateFormat.MEDIUM).format(Date(sample.timestampMillis)),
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

        if (roastSessionState.status == RoastSessionStatus.RUNNING) {
            val next = roastSession.accept(sample.toRoastSample())
            roastSessionState = next
            next.latestSample?.let(::maybeMarkCharge)
            maybeMarkDryEnd(next, sample.timestampMillis)
            val sessionSample = next.latestSample ?: return
            val sessionId = next.sessionId ?: return
            val debug = RoastSampleDebugSnapshot(
                txHex = sample.debug.lastTxHex,
                rxHex = sample.debug.lastRxHex,
                responseTimeMs = sample.debug.responseTimeMs,
                crcValid = sample.debug.crcValid,
                error = sample.debug.lastError,
            )
            backgroundExecutor.execute {
                val result = journalRepository.appendSample(sessionId, sessionSample, debug)
                if (!result.saved) {
                    runOnUiThread {
                        persistenceNotice = "即時畫面持續運作，但本機資料保存失敗：${result.errorMessage}"
                    }
                }
            }
        }
    }

    private fun maybeMarkDryEnd(snapshot: RoastSessionSnapshot, timestampMillis: Long) {
        if (eventsState.any { it.type.id == RoastEventTypes.DRY_END.id }) return
        if (eventsState.none { it.type.id == RoastEventTypes.CHARGE.id }) return
        if (eventsState.any { it.type.id == RoastEventTypes.FIRST_CRACK_START.id }) return
        val threshold = profileState.dryEndTemperatureC.toDoubleOrNull()?.takeIf { it > 0.0 } ?: return
        val btChannelId = activeSessionContext?.channels
            ?.firstOrNull { it.semanticRole == RoastChannelSemanticRole.BT }
            ?.channelId
            ?: return
        val currentBeanTemperature = snapshot.latestSample?.readings
            ?.firstOrNull { it.channelId == btChannelId && it.error == null }
            ?.value
            ?: return
        if (currentBeanTemperature >= threshold) {
            addRoastEvent(RoastEventTypes.DRY_END, timestampMillis = timestampMillis)
        }
    }

    private fun initialChannelState(index: Int, channel: ChannelProfile): MonitorChannelUiState =
        MonitorChannelUiState(
            label = channelDisplayLabel(effectiveProfile(), channel, index),
            unit = channel.unit,
        )

    private fun channelStateFromReading(
        profile: DeviceProfile,
        index: Int,
        channel: ChannelProfile,
        reading: ChannelReading?,
    ): MonitorChannelUiState = MonitorChannelUiState(
        label = channelDisplayLabel(profile, channel, index),
        rawValue = reading?.rawValue?.toString() ?: "—",
        value = reading?.scaledValue?.let { String.format(Locale.US, "%.1f", it) } ?: "—",
        unit = reading?.unit ?: channel.unit,
        error = reading?.error,
    )

    private fun channelDisplayLabel(profile: DeviceProfile, channel: ChannelProfile, index: Int): String = when (
        channelSemanticStore.role(profile, channel.id)
    ) {
        RoastChannelSemanticRole.ET -> "爐溫（ET）"
        RoastChannelSemanticRole.BT -> "豆溫（BT）"
        RoastChannelSemanticRole.OTHER -> "通道 ${index + 1}"
    }

    private fun ModbusSample.toRoastSample(): RoastSample = RoastSample(
        timestampMillis = timestampMillis,
        readings = readings.map { reading ->
            RoastChannelReading(
                channelId = reading.channelId,
                value = reading.scaledValue,
                unit = reading.unit,
                error = reading.error,
                rawValue = reading.rawValue,
            )
        },
    )

    private fun exportTarget(): RoastPersistedSession? = when (screen) {
        ArtisanAppScreen.ROAST_COMPLETE -> completedSession
        ArtisanAppScreen.HISTORY_DETAIL -> historyDetail
        else -> null
    }

    private fun buildAlog(): ArtisanAlogDocument? {
        val session = exportTarget() ?: run {
            showExportNotice("目前畫面沒有可匯出的已完成烘焙紀錄")
            return null
        }
        return try {
            ArtisanAlogExporter.export(session)
        } catch (error: Exception) {
            showExportNotice("無法建立 .alog：${error.message}")
            null
        }
    }

    private fun exportToLocal() {
        val document = buildAlog() ?: return
        pendingExport = document
        localSaveLauncher.launch(document.fileName)
    }

    private fun exportToDrive() {
        val document = buildAlog() ?: return
        pendingExport = document
        val stored = drivePreferences.getString(KEY_DRIVE_TREE_URI, null)?.let(Uri::parse)
        if (stored != null && saveDocumentToTree(stored, document)) {
            pendingExport = null
        } else {
            if (stored != null) drivePreferences.edit().remove(KEY_DRIVE_TREE_URI).apply()
            driveFolderLauncher.launch(stored)
        }
    }

    private fun saveDocumentToTree(treeUri: Uri, document: ArtisanAlogDocument): Boolean {
        return try {
            val parent = DocumentsContract.buildDocumentUriUsingTree(
                treeUri,
                DocumentsContract.getTreeDocumentId(treeUri),
            )
            val target = DocumentsContract.createDocument(
                contentResolver,
                parent,
                document.mimeType,
                document.fileName,
            ) ?: throw IllegalStateException("無法在目的資料夾建立檔案")
            writeDocumentOrThrow(target, document)
            showExportNotice("已保存 ${document.fileName}")
            true
        } catch (error: Exception) {
            showExportNotice("目的資料夾保存失敗：${error.message}")
            false
        }
    }

    private fun writeDocument(uri: Uri, document: ArtisanAlogDocument) {
        try {
            writeDocumentOrThrow(uri, document)
            showExportNotice("已保存 ${document.fileName}")
        } catch (error: Exception) {
            showExportNotice("保存失敗：${error.message}")
        }
    }

    private fun writeDocumentOrThrow(uri: Uri, document: ArtisanAlogDocument) {
        val output = contentResolver.openOutputStream(uri, "wt")
            ?: throw IllegalStateException("無法開啟輸出檔案")
        output.bufferedWriter(Charsets.UTF_8).use { it.write(document.content) }
    }

    private fun shareAlog() {
        val document = buildAlog() ?: return
        try {
            val exportDir = File(cacheDir, "alog-exports").apply { mkdirs() }
            val file = File(exportDir, document.fileName)
            file.writeText(document.content, Charsets.UTF_8)
            val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
            val send = Intent(Intent.ACTION_SEND).apply {
                type = document.mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            showExportNotice("已建立 ${document.fileName}；請在 Android 分享面板選擇目標")
            startActivity(Intent.createChooser(send, "分享 Artisan .alog"))
        } catch (error: Exception) {
            showExportNotice("分享檔案建立失敗：${error.message}")
        }
    }

    private fun showExportNotice(message: String) {
        exportNotice = message
    }

    companion object {
        private const val KEY_SELECTED_DEVICE_ADDRESS = "selectedDeviceAddress"
        private const val KEY_SCREEN = "screen"
        private const val KEY_PREP_BEAN_NAME = "prepBeanName"
        private const val KEY_CUSTOM_EVENT_NAME = "customEventName"
        private const val PROFILE_DIRECTORY_NAME = "device-profiles"
        private const val KEY_DRIVE_TREE_URI = "driveTreeUri"
    }

    private val roastSession: RoastSession
        get() = roastSessionViewModel.session
}
