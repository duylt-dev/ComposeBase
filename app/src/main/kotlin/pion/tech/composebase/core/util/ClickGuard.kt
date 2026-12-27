package pion.tech.composebase.core.util

import android.os.SystemClock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/** How long a button ignores further taps after one it accepted. The only place to change it. */
val SINGLE_CLICK_INTERVAL: Duration = 500.milliseconds

/** Accepts one click per [interval]. Ignored clicks do not extend the wait. */
class ClickGuard(
    private val interval: Duration = SINGLE_CLICK_INTERVAL,
    private val now: () -> Long = SystemClock::uptimeMillis,
) {
    private var lastAcceptedAt: Long? = null

    fun tryClick(): Boolean {
        val time = now()
        val last = lastAcceptedAt
        if (last != null && time - last < interval.inWholeMilliseconds) return false
        lastAcceptedAt = time
        return true
    }
}
