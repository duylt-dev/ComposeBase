package pion.tech.composebase.app

import androidx.annotation.StringRes
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import org.junit.Rule
import org.junit.Test
import pion.tech.composebase.R

/** Spam taps on the real app. Uses Settings because it needs no network. */
class MainActivitySpamTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun spamOpenThenSpamBack_returnsToTheFirstScreen() {
        repeat(ROUNDS) {
            spamIcon(R.string.settings_title)
            compose.onNodeWithText(text(R.string.settings_theme)).assertIsDisplayed()

            spamIcon(R.string.common_back)
            compose.onNodeWithText(text(R.string.posts_title)).assertIsDisplayed()
        }
    }

    private fun spamIcon(@StringRes description: Int) =
        compose.onNodeWithContentDescription(text(description))
            .performTouchInput { repeat(5) { click() } }

    private fun text(@StringRes id: Int) = compose.activity.getString(id)

    private companion object {
        const val ROUNDS = 5
    }
}
