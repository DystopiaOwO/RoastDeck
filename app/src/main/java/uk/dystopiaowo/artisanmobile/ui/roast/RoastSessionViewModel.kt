package uk.dystopiaowo.artisanmobile.ui.roast

import androidx.lifecycle.ViewModel
import uk.dystopiaowo.artisanmobile.roast.RoastSession

/**
 * Owns the current one-shot RoastSession across Activity recreation.
 *
 * A RoastSession itself remains IDLE -> RUNNING -> STOPPED. Starting another
 * roast explicitly replaces the completed instance through newSession().
 */
class RoastSessionViewModel : ViewModel() {
    @Volatile
    private var currentSession = RoastSession()

    val session: RoastSession
        get() = currentSession

    @Synchronized
    fun newSession(): RoastSession {
        check(currentSession.snapshot().status != uk.dystopiaowo.artisanmobile.roast.RoastSessionStatus.RUNNING) {
            "cannot replace a RUNNING roast session"
        }
        return RoastSession().also { currentSession = it }
    }
}
