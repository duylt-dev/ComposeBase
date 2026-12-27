package pion.tech.composebase.core.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Duration.Companion.milliseconds

class ClickGuardTest {
    private var time = 0L
    private val guard = ClickGuard(interval = 500.milliseconds, now = { time })

    @Test
    fun `the first click is accepted`() = assertTrue(guard.tryClick())

    @Test
    fun `clicks inside the interval are ignored`() {
        guard.tryClick()
        time = 499
        assertFalse(guard.tryClick())
    }

    @Test
    fun `non-stop tapping still gets one click through per interval`() {
        val accepted = (0L..1_000L step 100).count {
            time = it
            guard.tryClick()
        }
        assertEquals("accepted at 0, 500 and 1000 ms", 3, accepted)
    }
}
