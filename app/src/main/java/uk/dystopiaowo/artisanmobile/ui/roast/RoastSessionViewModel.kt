package uk.dystopiaowo.artisanmobile.ui.roast

import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import uk.dystopiaowo.artisanmobile.RoastFinishCoordinator
import uk.dystopiaowo.artisanmobile.RoastFinishState
import uk.dystopiaowo.artisanmobile.roast.RoastCompletionRetryState
import uk.dystopiaowo.artisanmobile.roast.RoastEvent
import uk.dystopiaowo.artisanmobile.roast.RoastEventStore
import uk.dystopiaowo.artisanmobile.roast.RoastEventTemperatureSnapshot
import uk.dystopiaowo.artisanmobile.roast.RoastJournalRepository
import uk.dystopiaowo.artisanmobile.roast.RoastPersistedSession
import uk.dystopiaowo.artisanmobile.roast.RoastSession
import uk.dystopiaowo.artisanmobile.roast.RoastSessionStatus

/**
 * Owns the current one-shot RoastSession across Activity recreation.
 *
 * A RoastSession itself remains IDLE -> RUNNING -> STOPPED. Starting another
 * roast explicitly replaces the completed instance through newSession().
 */
class RoastSessionViewModel @JvmOverloads constructor(
    private val journalExecutor: ExecutorService = Executors.newSingleThreadExecutor(),
    private val executeOnMain: (() -> Unit) -> Unit = { task -> Handler(Looper.getMainLooper()).post { task() } },
) : ViewModel() {
    @Volatile
    private var currentSession = RoastSession()
    private var cleared = false

    internal var eventStore = RoastEventStore()
        private set
    internal var eventsState by mutableStateOf<List<RoastEvent>>(emptyList())
    internal val completionRetryState = RoastCompletionRetryState()
    internal var activeSessionContext: RoastPersistedSession? = null
    internal var finishState by mutableStateOf<RoastFinishState?>(null)
        private set

    val session: RoastSession
        get() = currentSession

    @Synchronized
    fun newSession(): RoastSession {
        check(currentSession.snapshot().status != RoastSessionStatus.RUNNING && !hasUnfinishedCompletion) {
            "cannot replace a RUNNING roast session"
        }
        eventStore = RoastEventStore()
        eventsState = emptyList()
        completionRetryState.markCompleted()
        activeSessionContext = null
        finishState = null
        return RoastSession().also { currentSession = it }
    }

    internal val hasUnfinishedCompletion: Boolean
        get() = finishState is RoastFinishState.Saving || completionRetryState.isPending

    /** Never overwrite an in-memory session or pending event with an older journal snapshot. */
    internal fun restoreRunningSessionIfIdle(persisted: RoastPersistedSession): Boolean {
        val current = currentSession.snapshot()
        if (current.status != RoastSessionStatus.IDLE) {
            require(current.sessionId == persisted.sessionId) { "偵測到另一筆未完成烘焙：${persisted.beanName}" }
            if (activeSessionContext == null) activeSessionContext = persisted
            return false
        }
        currentSession.restore(persisted.snapshot)
        eventStore = RoastEventStore().also { it.restore(persisted.events) }
        eventsState = eventStore.snapshot()
        completionRetryState.markCompleted()
        activeSessionContext = persisted
        return true
    }

    internal fun executeJournal(task: () -> Unit) = journalExecutor.execute(task)

    internal fun finish(
        repository: RoastJournalRepository,
        timestampMillis: Long,
        temperatureSnapshot: RoastEventTemperatureSnapshot?,
    ) {
        if (finishState is RoastFinishState.Saving) return
        RoastFinishCoordinator(
            session = currentSession,
            events = eventStore,
            repository = repository,
            retryState = completionRetryState,
            executeInBackground = ::executeJournal,
            executeOnMain = executeOnMain,
        ).finish(
            timestampMillis = timestampMillis,
            temperatureSnapshot = temperatureSnapshot,
            onEventsChanged = { eventsState = it },
            onStateChanged = { state ->
                finishState = state
                if (state is RoastFinishState.Completed) activeSessionContext = state.session
                if (cleared && state !is RoastFinishState.Saving) journalExecutor.shutdown()
            },
        )
    }

    internal fun clearCompleted() {
        if (finishState is RoastFinishState.Completed) finishState = null
    }

    override fun onCleared() {
        cleared = true
        // A successful Drop still needs its main-thread continuation to enqueue completion.
        if (finishState !is RoastFinishState.Saving) journalExecutor.shutdown()
        super.onCleared()
    }
}
