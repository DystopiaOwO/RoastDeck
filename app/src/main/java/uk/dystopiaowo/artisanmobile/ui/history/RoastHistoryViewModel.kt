package uk.dystopiaowo.artisanmobile.ui.history

import androidx.lifecycle.ViewModel
import java.util.concurrent.Executor
import java.util.concurrent.Executors
import uk.dystopiaowo.artisanmobile.roast.RoastRateOfRiseCalculator
import uk.dystopiaowo.artisanmobile.roast.RoastRateOfRiseSeries
import uk.dystopiaowo.artisanmobile.roast.RoastSessionRecord
import uk.dystopiaowo.artisanmobile.roast.RoastSessionRepository
import uk.dystopiaowo.artisanmobile.roast.RoastSessionSaveResult
import uk.dystopiaowo.artisanmobile.ui.roast.RoastChartChannelDefinition

data class RoastHistoryListItem(
    val sessionId: String,
    val startTimeMillis: Long,
    val durationMillis: Long,
    val profileId: String,
    val channelIds: List<String>,
)

data class RoastHistoryDetail(
    val record: RoastSessionRecord,
    val chartChannels: List<RoastChartChannelDefinition>,
    val rateOfRise: List<RoastRateOfRiseSeries>,
)

data class RoastHistoryUiState(
    val loading: Boolean = false,
    val sessions: List<RoastHistoryListItem> = emptyList(),
    val detail: RoastHistoryDetail? = null,
    val errorMessage: String? = null,
)

fun interface RoastHistoryObserver {
    fun onStateChanged(state: RoastHistoryUiState)
}

/** Coordinates history loading without exposing a persistence implementation to UI. */
class RoastHistoryViewModel @JvmOverloads constructor(
    private val executor: Executor = Executors.newSingleThreadExecutor(),
) : ViewModel() {
    private val lock = Any()
    private val observers = linkedSetOf<RoastHistoryObserver>()
    private var repository: RoastSessionRepository? = null
    private var current = RoastHistoryUiState()

    fun state(): RoastHistoryUiState = synchronized(lock) { current }

    fun bind(repository: RoastSessionRepository) {
        synchronized(lock) { this.repository = repository }
        reload()
    }

    fun observe(observer: RoastHistoryObserver): AutoCloseable {
        val initial: RoastHistoryUiState
        synchronized(lock) {
            observers += observer
            initial = current
        }
        observer.onStateChanged(initial)
        return AutoCloseable { synchronized(lock) { observers -= observer } }
    }

    fun reload() {
        val repository = synchronized(lock) { repository } ?: return
        update { copy(loading = true, errorMessage = null) }
        executor.execute {
            try {
                val records = repository.list()
                update {
                    copy(
                        loading = false,
                        sessions = records.map(::toListItem),
                        errorMessage = null,
                    )
                }
            } catch (error: Exception) {
                update {
                    copy(loading = false, errorMessage = error.message ?: "無法讀取烘焙歷史")
                }
            }
        }
    }

    fun openSession(sessionId: String) {
        val repository = synchronized(lock) { repository } ?: return
        update { copy(loading = true, errorMessage = null) }
        executor.execute {
            try {
                val record = repository.load(sessionId)
                    ?: throw IllegalStateException("找不到這筆烘焙歷史")
                update {
                    copy(
                        loading = false,
                        detail = toDetail(record),
                        errorMessage = null,
                    )
                }
            } catch (error: Exception) {
                update {
                    copy(loading = false, errorMessage = error.message ?: "無法開啟烘焙歷史")
                }
            }
        }
    }

    fun closeDetail() {
        update { copy(detail = null, errorMessage = null) }
    }

    fun save(record: RoastSessionRecord, onComplete: (RoastSessionSaveResult) -> Unit = {}) {
        val repository = synchronized(lock) { repository } ?: return
        executor.execute {
            val result = try {
                repository.save(record)
            } catch (error: Exception) {
                RoastSessionSaveResult(
                    sessionId = record.sessionId,
                    saved = false,
                    errorMessage = error.message ?: "無法保存烘焙 Session",
                )
            }
            if (result.saved) reload() else update { copy(errorMessage = result.errorMessage) }
            onComplete(result)
        }
    }

    override fun onCleared() {
        if (executor is java.util.concurrent.ExecutorService) executor.shutdownNow()
        super.onCleared()
    }

    private fun toListItem(record: RoastSessionRecord): RoastHistoryListItem = RoastHistoryListItem(
        sessionId = record.sessionId,
        startTimeMillis = requireNotNull(record.snapshot.startTimeMillis),
        durationMillis = record.snapshot.elapsedMillis,
        profileId = requireNotNull(record.snapshot.profile).profileId,
        channelIds = record.channelMetadata.map { it.channelId },
    )

    private fun toDetail(record: RoastSessionRecord): RoastHistoryDetail {
        val channels = record.channelMetadata.map { metadata ->
            RoastChartChannelDefinition(
                channelId = metadata.channelId,
                label = historyChannelLabel(metadata.channelId),
                unit = metadata.unit,
            )
        }
        return RoastHistoryDetail(
            record = record,
            chartChannels = channels,
            rateOfRise = RoastRateOfRiseCalculator.calculate(
                snapshot = record.snapshot,
                channelIds = channels.map { it.channelId },
            ),
        )
    }

    private fun historyChannelLabel(channelId: String): String = when (channelId.trim().lowercase()) {
        "et", "environment", "environment-temperature", "environment_temperature" -> "環境溫度（ET）"
        "bt", "bean", "bean-temperature", "bean_temperature" -> "豆溫（BT）"
        else -> channelId
    }

    private fun update(reducer: RoastHistoryUiState.() -> RoastHistoryUiState) {
        val changed: RoastHistoryUiState
        val callbacks: List<RoastHistoryObserver>
        synchronized(lock) {
            current = current.reducer()
            changed = current
            callbacks = observers.toList()
        }
        callbacks.forEach { it.onStateChanged(changed) }
    }
}
