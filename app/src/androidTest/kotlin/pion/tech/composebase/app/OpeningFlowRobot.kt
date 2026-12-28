package pion.tech.composebase.app

import android.os.SystemClock
import androidx.annotation.StringRes
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.rules.ActivityScenarioRule
import pion.tech.composebase.R
import pion.tech.composebase.core.util.SINGLE_CLICK_INTERVAL

internal typealias MainActivityRule = AndroidComposeTestRule<ActivityScenarioRule<MainActivity>, MainActivity>

internal fun MainActivityRule.text(@StringRes id: Int): String = activity.getString(id)

/**
 * Waits because the splash delay and the Activity restart are not part of Compose's idle state.
 * Displayed, not only present: the pager prepares the next page before it is on screen.
 */
internal fun MainActivityRule.awaitText(text: String) = waitUntil(TIMEOUT_MILLIS) {
    val nodes = onAllNodesWithText(text)
    nodes.fetchSemanticsNodes().indices.any { nodes[it].isDisplayed() }
}

/** Walks from the splash screen to Home, in English. */
internal fun MainActivityRule.passOpeningFlow() {
    pickEnglish()
    passOnboarding()
    awaitText(ENGLISH_PAYWALL)
    onNodeWithContentDescription(text(R.string.common_close)).performClick()
    awaitText(text(R.string.posts_title))
}

internal fun MainActivityRule.pickEnglish() {
    awaitText(ENGLISH)
    onAllNodesWithText(ENGLISH)[0].performClick()
    onNodeWithContentDescription(text(R.string.common_continue)).performClick()
    awaitText(ENGLISH_WELCOME)
}

/** Pauses between taps: the Next button ignores a second tap inside its click interval. */
internal fun MainActivityRule.passOnboarding() {
    listOf(R.string.onboarding_offline_title, R.string.onboarding_personal_title).forEach { nextTitle ->
        onNodeWithText(text(R.string.common_next)).performClick()
        awaitText(text(nextTitle))
        SystemClock.sleep(SINGLE_CLICK_INTERVAL.inWholeMilliseconds)
    }
    onNodeWithText(text(R.string.onboarding_start)).performClick()
}

private const val TIMEOUT_MILLIS = 15_000L
private const val ENGLISH = "English"
internal const val ENGLISH_WELCOME = "Welcome"
internal const val ENGLISH_PAYWALL = "Go Premium"
