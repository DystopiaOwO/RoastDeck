package uk.dystopiaowo.artisanmobile.roast

data class RoastProfileMetadata(
    val profileId: String,
    val profileVersion: String,
) {
    init {
        require(profileId.isNotBlank()) { "profileId must not be blank" }
        require(profileVersion.isNotBlank()) { "profileVersion must not be blank" }
    }
}

data class RoastChannelReading(
    val channelId: String,
    val value: Double?,
    val unit: String?,
    val error: String? = null,
) {
    init {
        require(channelId.isNotBlank()) { "channelId must not be blank" }
        require(value == null || value.isFinite()) { "value must be finite when present" }
    }
}

data class RoastSample(
    val timestampMillis: Long,
    val readings: List<RoastChannelReading>,
)

data class RoastSessionSample(
    val timestampMillis: Long,
    val elapsedMillis: Long,
    val readings: List<RoastChannelReading>,
)

enum class RoastSessionStatus {
    IDLE,
    RUNNING,
    STOPPED,
}

data class RoastSessionSnapshot(
    val status: RoastSessionStatus,
    val profile: RoastProfileMetadata? = null,
    val startTimeMillis: Long? = null,
    val endTimeMillis: Long? = null,
    val elapsedMillis: Long = 0,
    val samples: List<RoastSessionSample> = emptyList(),
) {
    val latestSample: RoastSessionSample?
        get() = samples.lastOrNull()
}

fun interface RoastSessionObserver {
    fun onStateChanged(snapshot: RoastSessionSnapshot)
}

fun interface RoastTimeSource {
    fun now(): Long
}

/**
 * In-memory, one-shot roast session state machine.
 *
 * The session start timestamp is the timebase origin. Each accepted sample keeps
 * its source timestamp and receives elapsed time calculated as
 * max(0, sample.timestampMillis - startTimeMillis). Samples are retained in
 * arrival order, including readings with missing values or errors.
 */
class RoastSession @JvmOverloads constructor(
    private val timeSource: RoastTimeSource = RoastTimeSource { System.currentTimeMillis() },
) {
    private val lock = Any()
    private var current = RoastSessionSnapshot(status = RoastSessionStatus.IDLE)
    private val observers = linkedSetOf<RoastSessionObserver>()

    fun snapshot(): RoastSessionSnapshot = synchronized(lock) { current }

    fun start(
        profile: RoastProfileMetadata,
        startTimeMillis: Long = timeSource.now(),
    ): RoastSessionSnapshot {
        return transition { previous ->
            check(previous.status == RoastSessionStatus.IDLE) {
                "A roast session can only start from IDLE"
            }
            RoastSessionSnapshot(
                status = RoastSessionStatus.RUNNING,
                profile = profile,
                startTimeMillis = startTimeMillis,
            )
        }
    }

    /** Ignore samples outside RUNNING while preserving the current state. */
    fun accept(sample: RoastSample): RoastSessionSnapshot {
        var next: RoastSessionSnapshot? = null
        var callbacks: List<RoastSessionObserver> = emptyList()
        synchronized(lock) {
            if (current.status != RoastSessionStatus.RUNNING) return current
            val startTime = requireNotNull(current.startTimeMillis)
            val elapsedMillis = (sample.timestampMillis - startTime).coerceAtLeast(0)
            val sessionSample = RoastSessionSample(
                timestampMillis = sample.timestampMillis,
                elapsedMillis = elapsedMillis,
                readings = sample.readings.toList(),
            )
            next = current.copy(
                elapsedMillis = maxOf(current.elapsedMillis, elapsedMillis),
                samples = current.samples + sessionSample,
            )
            current = requireNotNull(next)
            callbacks = observers.toList()
        }
        val result = requireNotNull(next)
        callbacks.forEach { it.onStateChanged(result) }
        return result
    }

    fun stop(endTimeMillis: Long = timeSource.now()): RoastSessionSnapshot {
        return transition { previous ->
            if (previous.status != RoastSessionStatus.RUNNING) return@transition previous
            val startTime = requireNotNull(previous.startTimeMillis)
            previous.copy(
                status = RoastSessionStatus.STOPPED,
                endTimeMillis = endTimeMillis,
                elapsedMillis = maxOf(
                    previous.elapsedMillis,
                    (endTimeMillis - startTime).coerceAtLeast(0),
                ),
            )
        }
    }

    fun observe(observer: RoastSessionObserver): AutoCloseable {
        val initial: RoastSessionSnapshot
        synchronized(lock) {
            observers += observer
            initial = current
        }
        observer.onStateChanged(initial)
        return AutoCloseable {
            synchronized(lock) { observers -= observer }
        }
    }

    private fun transition(
        reducer: (RoastSessionSnapshot) -> RoastSessionSnapshot,
    ): RoastSessionSnapshot {
        val next: RoastSessionSnapshot
        val callbacks: List<RoastSessionObserver>
        synchronized(lock) {
            next = reducer(current)
            current = next
            callbacks = observers.toList()
        }
        callbacks.forEach { it.onStateChanged(next) }
        return next
    }
}
