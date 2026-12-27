package pion.tech.composebase.feature.onboarding

import pion.tech.composebase.core.mvi.UiEffect
import pion.tech.composebase.core.mvi.UiIntent
import pion.tech.composebase.core.mvi.UiState

/** In display order. Text and picture of each page are in `OnboardingPageContent.kt`. */
enum class OnboardingPage { WELCOME, OFFLINE, PERSONAL }

data class OnboardingState(
    val pages: List<OnboardingPage> = OnboardingPage.entries,
    val currentPage: Int = 0,
) : UiState {
    val isLastPage: Boolean get() = currentPage == pages.lastIndex
}

sealed interface OnboardingIntent : UiIntent {
    /** The page that fills most of the screen changed, by a swipe or a requested scroll. */
    data class PageShown(val page: Int) : OnboardingIntent
    data object NextClicked : OnboardingIntent
    data object BackClicked : OnboardingIntent
}

sealed interface OnboardingEffect : UiEffect {
    data class ScrollToPage(val page: Int) : OnboardingEffect
    data object NavigateNext : OnboardingEffect
}
