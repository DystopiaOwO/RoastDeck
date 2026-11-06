package uk.dystopiaowo.artisanmobile.recording

import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.util.Log
import java.util.concurrent.Executors
import uk.dystopiaowo.artisanmobile.domain.BluetoothDeviceInfo
import uk.dystopiaowo.artisanmobile.driver.ModbusDeviceRepository
import uk.dystopiaowo.artisanmobile.driver.ModbusPollingSession
import uk.dystopiaowo.artisanmobile.driver.ModbusSample
import uk.dystopiaowo.artisanmobile.driver.ModbusSampleListener
import uk.dystopiaowo.artisanmobile.persistence.SQLiteRoastJournalRepository
import uk.dystopiaowo.artisanmobile.profile.DeviceProfile
import uk.dystopiaowo.artisanmobile.roast.RoastChannelReading
import uk.dystopiaowo.artisanmobile.roast.RoastChannelSemanticRole
import uk.dystopiaowo.artisanmobile.roast.RoastEvent
import uk.dystopiaowo.artisanmobile.roast.RoastEventStore
import uk.dystopiaowo.artisanmobile.roast.RoastEventTemperatureSnapshot
import uk.dystopiaowo.artisanmobile.roast.RoastEventType
import uk.dystopiaowo.artisanmobile.roast.RoastEventTypes
import uk.dystopiaowo.artisanmobile.roast.RoastPersistedSession
import uk.dystopiaowo.artisanmobile.roast.RoastSample
import uk.dystopiaowo.artisanmobile.roast.RoastSampleDebugSnapshot
import uk.dystopiaowo.artisanmobile.roast.RoastSession
import uk.dystopiaowo.artisanmobile.roast.RoastSessionStatus
import uk.dystopiaowo.artisanmobile.transport.BluetoothClassicSppTransport
import uk.dystopiaowo.artisanmobile.transport.BluetoothSppTransportRegistry
import uk.dystopiaowo.artisanmobile.transport.SppConnectionSnapshot
import uk.dystopiaowo.artisanmobile.transport.SppConnectionState

/** Process-owned recording state. All state transitions are made on the main thread. */
internal class RoastRuntime private constructor(private val context: Context) {
    interface Listener {
        fun onSessionReplaced()
        fun onConnection(snapshot: SppConnectionSnapshot)
        fun onSample(sample: ModbusSample, device: BluetoothDeviceInfo)
        fun onEvents(events: List<RoastEvent>)
        fun onError(message: String)
    }

    val executor = Executors.newSingleThreadExecutor()
    val journal = SQLiteRoastJournalRepository(context)
    var session = RoastSession()
        private set
    var activeSessionContext: RoastPersistedSession? = null
    var runningProfile: DeviceProfile? = null
    var eventStore = RoastEventStore()
        set(value) {
            field = value
            listeners.toList().forEach { it.onEvents(value.snapshot()) }
        }
    var dryEndTemperature: Double? = null
    var startInProgress = false
    var device: BluetoothDeviceInfo? = null
        private set
    var transport: BluetoothClassicSppTransport? = null
        private set

    private val handler = Handler(Looper.getMainLooper())
    private val listeners = linkedSetOf<Listener>()
    private var profile: DeviceProfile? = null
    private var polling: ModbusPollingSession? = null
    private var removeTransportListener: (() -> Unit)? = null
    private var generation = 0
    private var reconnectEnabled = false
    private var latestSample: ModbusSample? = null
    private var continuity: RecordingContinuity? = null
    val hasActiveRecording: Boolean get() = continuity != null && foregroundActive
    private var foregroundActive = false
    private var foregroundStarting = false
    private val foregroundCallbacks = mutableListOf<(String?) -> Unit>()
    private val reconnect = Runnable {
        if (isRecording() && foregroundActive && reconnectEnabled) transport?.connect()
    }

    fun addListener(listener: Listener): () -> Unit {
        listeners += listener
        listener.onEvents(eventStore.snapshot())
        transport?.snapshot()?.let(listener::onConnection)
        val currentDevice = device
        val sample = latestSample
        if (currentDevice != null && sample != null) listener.onSample(sample, currentDevice)
        return { listeners -= listener }
    }

    fun newSession(): RoastSession {
        check(!isRecording()) { "cannot replace a RUNNING roast session" }
        return RoastSession().also {
            session = it
            listeners.toList().forEach(Listener::onSessionReplaced)
        }
    }

    fun ensureForeground(callback: (String?) -> Unit) {
        if (foregroundActive) {
            callback(null)
            return
        }
        foregroundCallbacks += callback
        if (foregroundStarting) return
        foregroundStarting = true
        try {
            context.startForegroundService(Intent(context, RoastForegroundService::class.java))
        } catch (error: RuntimeException) {
            foregroundStarted(error.message ?: error.javaClass.simpleName)
        }
    }

    fun foregroundStarted(error: String?) {
        foregroundStarting = false
        foregroundActive = error == null
        val callbacks = foregroundCallbacks.toList()
        foregroundCallbacks.clear()
        callbacks.forEach { it(error) }
    }

    fun foregroundStopped() {
        foregroundActive = false
        if (isRecording()) {
            continuity?.interrupt(System.currentTimeMillis(), "烘焙前景服務已停止")
            stopPolling()
            handler.removeCallbacks(reconnect)
            reportError("烘焙前景服務已停止，取樣已中斷；請重新開啟 App")
        }
    }

    fun stopForeground() {
        context.stopService(Intent(context, RoastForegroundService::class.java))
    }

    fun beginRecording(persisted: RoastPersistedSession, recordingProfile: DeviceProfile, threshold: Double?) {
        activeSessionContext = persisted
        runningProfile = recordingProfile
        dryEndTemperature = threshold
        continuity = RecordingContinuity(
            session = session,
            channels = persisted.channels,
            pollingIntervalMs = recordingProfile.pollingIntervalMs,
            append = { sample, debug ->
                executor.execute {
                    val result = journal.appendSample(persisted.sessionId, sample, debug)
                    if (!result.saved) {
                        handler.post { reportError("本機資料保存失敗：${result.errorMessage}") }
                    }
                }
            },
            log = { Log.w(TAG, "session=${persisted.sessionId} $it") },
        )
        reconnectEnabled = device != null
        val currentTransport = transport
        if (currentTransport?.snapshot()?.state == SppConnectionState.CONNECTED) {
            startPolling()
        } else {
            continuity?.interrupt(System.currentTimeMillis(), currentTransport?.snapshot()?.lastError ?: "裝置未連線")
            scheduleReconnect()
        }
    }

    fun finishRecording() {
        continuity = null
        handler.removeCallbacks(reconnect)
        stopForeground()
    }

    fun bindDevice(selectedProfile: DeviceProfile, selectedDevice: BluetoothDeviceInfo) {
        val nextTransport = BluetoothSppTransportRegistry.getOrCreate(context, selectedProfile, selectedDevice)
        device = selectedDevice
        profile = selectedProfile
        if (transport === nextTransport) {
            onConnection(nextTransport.snapshot())
            return
        }
        if (isRecording()) reconnectEnabled = true
        stopPolling()
        removeTransportListener?.invoke()
        transport?.disconnect()
        transport = nextTransport
        latestSample = null
        removeTransportListener = nextTransport.addStateListener { snapshot ->
            handler.post {
                if (transport === nextTransport) onConnection(snapshot)
            }
        }
    }

    fun connect() {
        reconnectEnabled = true
        transport?.connect()
    }

    fun disconnect() {
        reconnectEnabled = false
        handler.removeCallbacks(reconnect)
        transport?.disconnect("使用者中斷連線")
    }

    fun reconnect() {
        reconnectEnabled = true
        transport?.reconnect()
    }

    fun resetDevice() {
        reconnectEnabled = false
        handler.removeCallbacks(reconnect)
        stopPolling()
        removeTransportListener?.invoke()
        removeTransportListener = null
        transport?.disconnect()
        transport = null
        device = null
        profile = null
        latestSample = null
    }

    fun addEvent(type: RoastEventType, note: String?, timestampMillis: Long) {
        val snapshot = session.snapshot()
        if (snapshot.status != RoastSessionStatus.RUNNING) return
        val temperatures = snapshot.latestSample?.readings
            ?.filter { it.error == null && it.value != null }
            ?.associate { it.channelId to requireNotNull(it.value) }
            .orEmpty()
        val event = eventStore.addEvent(
            session = snapshot,
            type = type,
            timestampMillis = timestampMillis,
            temperatureSnapshot = temperatures.takeIf { it.isNotEmpty() }?.let(::RoastEventTemperatureSnapshot),
            note = note,
        )
        listeners.toList().forEach { it.onEvents(eventStore.snapshot()) }
        val sessionId = requireNotNull(snapshot.sessionId)
        executor.execute {
            val result = journal.upsertEvent(sessionId, event)
            if (!result.saved) handler.post { reportError("事件已記錄，但本機保存失敗：${result.errorMessage}") }
        }
    }

    private fun onConnection(snapshot: SppConnectionSnapshot) {
        listeners.toList().forEach { it.onConnection(snapshot) }
        when (snapshot.state) {
            SppConnectionState.CONNECTED -> {
                handler.removeCallbacks(reconnect)
                startPolling()
            }
            SppConnectionState.DISCONNECTED, SppConnectionState.ERROR -> {
                stopPolling()
                if (isRecording()) {
                    continuity?.interrupt(System.currentTimeMillis(), snapshot.lastError ?: "藍牙連線中斷")
                    scheduleReconnect()
                }
            }
            SppConnectionState.CONNECTING -> stopPolling()
        }
    }

    private fun startPolling() {
        if (polling != null) return
        val currentTransport = transport ?: return
        val currentProfile = if (isRecording()) runningProfile ?: profile else profile
        val currentDevice = device ?: return
        val repository = ModbusDeviceRepository(
            profile = currentProfile ?: return,
            transport = currentTransport,
            timeSource = { System.currentTimeMillis() },
        )
        val pollGeneration = ++generation
        polling = ModbusPollingSession(repository).also { poller ->
            poller.start(ModbusSampleListener { sample ->
                handler.post {
                    if (generation == pollGeneration) onSample(sample, currentDevice)
                }
            }, { error ->
                handler.post {
                    if (generation == pollGeneration) {
                        currentTransport.disconnect("輪詢失敗：${error.message ?: error.javaClass.simpleName}")
                    }
                }
            })
        }
    }

    private fun stopPolling() {
        generation++
        polling?.close()
        polling = null
    }

    private fun onSample(sample: ModbusSample, selectedDevice: BluetoothDeviceInfo) {
        latestSample = sample
        if (isRecording()) {
            continuity?.record(
                RoastSample(sample.timestampMillis, sample.readings.map {
                    RoastChannelReading(it.channelId, it.scaledValue, it.unit, it.error, it.rawValue)
                }),
                RoastSampleDebugSnapshot(
                    sample.debug.lastTxHex, sample.debug.lastRxHex, sample.debug.responseTimeMs,
                    sample.debug.crcValid, sample.debug.lastError,
                ),
            )
            maybeMarkDryEnd(sample.timestampMillis)
        }
        listeners.toList().forEach { it.onSample(sample, selectedDevice) }
        if (sample.readings.isNotEmpty() && sample.readings.all { it.error != null }) {
            transport?.disconnect(sample.readings.joinToString { "${it.channelId}: ${it.error}" })
        }
    }

    private fun maybeMarkDryEnd(timestampMillis: Long) {
        val events = eventStore.snapshot()
        if (events.any { it.type.id == RoastEventTypes.DRY_END.id } ||
            events.none { it.type.id == RoastEventTypes.CHARGE.id } ||
            events.any { it.type.id == RoastEventTypes.FIRST_CRACK_START.id }
        ) return
        val threshold = dryEndTemperature?.takeIf { it > 0.0 } ?: return
        val btChannel = activeSessionContext?.channels
            ?.firstOrNull { it.semanticRole == RoastChannelSemanticRole.BT }?.channelId ?: return
        val temperature = session.snapshot().latestSample?.readings
            ?.firstOrNull { it.channelId == btChannel && it.error == null }?.value ?: return
        if (temperature >= threshold) addEvent(RoastEventTypes.DRY_END, null, timestampMillis)
    }

    private fun scheduleReconnect() {
        handler.removeCallbacks(reconnect)
        if (isRecording() && foregroundActive && reconnectEnabled && transport != null) {
            handler.postDelayed(reconnect, RECONNECT_DELAY_MS)
        }
    }

    private fun reportError(message: String) {
        Log.e(TAG, message)
        listeners.toList().forEach { it.onError(message) }
    }

    private fun isRecording() = session.snapshot().status == RoastSessionStatus.RUNNING

    companion object {
        private const val TAG = "RoastRecording"
        private const val RECONNECT_DELAY_MS = 3000L
        @Volatile private var instance: RoastRuntime? = null

        fun get(context: Context): RoastRuntime = instance ?: synchronized(this) {
            instance ?: RoastRuntime(context.applicationContext).also { instance = it }
        }
    }
}
