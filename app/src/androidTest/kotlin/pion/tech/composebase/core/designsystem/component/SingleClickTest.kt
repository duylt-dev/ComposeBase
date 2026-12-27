package pion.tech.composebase.core.designsystem.component

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SingleClickTest {
    @get:Rule
    val compose = createComposeRule()

    private var clicks = 0

    @Test
    fun appButton_runsOnce() = assertSpamRunsOnce {
        AppButton(onClick = { clicks++ }) { Text(LABEL) }
    }

    @Test
    fun appIconButton_runsOnce() = assertSpamRunsOnce {
        AppIconButton(onClick = { clicks++ }) { Text(LABEL) }
    }

    @Test
    fun appCard_runsOnce() = assertSpamRunsOnce {
        AppCard(onClick = { clicks++ }) { Text(LABEL) }
    }

    @Test
    fun singleClickable_runsOnce() = assertSpamRunsOnce {
        Text(LABEL, Modifier.singleClickable { clicks++ })
    }

    private fun assertSpamRunsOnce(content: @Composable () -> Unit) {
        compose.setContent(content)
        /** One batch, so all taps land well inside the guard's interval. */
        compose.onNodeWithText(LABEL).performTouchInput { repeat(5) { click() } }
        compose.runOnIdle { assertEquals(1, clicks) }
    }

    private companion object {
        const val LABEL = "Tap"
    }
}
