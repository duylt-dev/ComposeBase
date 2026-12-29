package pion.tech.composebase.core.ads

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class LaunchOnceWhenTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun runsOnceWhenThePageOpens_andNotAgainAfterAHalfSwipe() {
        var isPageOpen by mutableStateOf(false)
        var runCount = 0
        compose.setContent { LaunchOnceWhen(isPageOpen) { runCount++ } }
        compose.runOnIdle { assertEquals(0, runCount) }

        listOf(true, false, true).forEach { isOpen ->
            compose.runOnIdle { isPageOpen = isOpen }
            compose.runOnIdle { assertEquals(1, runCount) }
        }
    }
}
