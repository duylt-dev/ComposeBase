package pion.tech.composebase.data.repository

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

class ChangeDialogDurationTest {
    @Test
    fun `a missing or broken value falls back to five seconds`() {
        listOf("", "abc", "5s").forEach { assertEquals(5.seconds, it.toChangeDialogDuration()) }
    }

    @Test
    fun `a number is read as milliseconds`() {
        assertEquals(3.seconds, "3000".toChangeDialogDuration())
        assertEquals(Duration.ZERO, "0".toChangeDialogDuration())
    }
}
