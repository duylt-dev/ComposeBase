package pion.tech.composebase.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.lifecycle.Lifecycle
import androidx.test.espresso.Espresso
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import pion.tech.composebase.R

/** The real app from splash to Home, and what Back does afterwards. */
class OpeningFlowTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun flowEndsAtHome_andBackLeavesTheApp() {
        compose.passOpeningFlow()

        Espresso.pressBackUnconditionally()

        compose.waitUntil(BACK_TIMEOUT_MILLIS) {
            compose.activityRule.scenario.state != Lifecycle.State.RESUMED
        }
    }

    @Test
    fun languagePickedInSettings_isAppliedAndReturnsToSettings() {
        compose.passOpeningFlow()
        openLanguageFromSettings(R.string.settings_title)

        pickLanguage("Tiếng Việt", R.string.common_continue)
        compose.awaitText("Giao diện")
        assertEquals("Cài đặt", compose.text(R.string.settings_title))

        compose.onNodeWithText(compose.text(R.string.settings_language)).performClick()
        pickLanguage("English", R.string.common_continue)
        compose.awaitText("Theme")
    }

    @Test
    fun paywallFromSettings_returnsToSettings() {
        compose.passOpeningFlow()
        compose.onNodeWithContentDescription(compose.text(R.string.settings_title)).performClick()
        compose.onNodeWithText(compose.text(R.string.iap_title)).performClick()
        compose.awaitText(compose.text(R.string.iap_subtitle))

        compose.onNodeWithContentDescription(compose.text(R.string.common_close)).performClick()

        compose.awaitText(compose.text(R.string.settings_theme))
        compose.onNodeWithText(compose.text(R.string.settings_theme)).assertIsDisplayed()
    }

    @Test
    fun backOnTheLastContentPage_returnsToThePreviousPage() {
        compose.pickEnglish()
        compose.openLastContentPage()

        Espresso.pressBack()

        compose.awaitText(compose.text(R.string.onboarding_offline_title))
    }

    private fun openLanguageFromSettings(settings: Int) {
        compose.onNodeWithContentDescription(compose.text(settings)).performClick()
        compose.onNodeWithText(compose.text(R.string.settings_language)).performClick()
        compose.awaitText(compose.text(R.string.language_title))
    }

    private fun pickLanguage(nativeName: String, continueLabel: Int) {
        compose.waitForIdle()
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(nativeName))
        compose.onAllNodes(hasText(nativeName))[0].performClick()
        compose.onNodeWithContentDescription(compose.text(continueLabel)).performClick()
    }

    private companion object {
        const val BACK_TIMEOUT_MILLIS = 5_000L
    }
}
