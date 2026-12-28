package pion.tech.composebase.feature.splash

import pion.tech.composebase.core.mvi.UiEffect
import pion.tech.composebase.core.mvi.UiIntent
import pion.tech.composebase.core.mvi.UiState
import pion.tech.composebase.domain.model.SplashAdFormat

/** [isLoading] is false once the splash is over. Add fields when it shows real loading progress. */
data class SplashState(val isLoading: Boolean = true) : UiState

sealed interface SplashIntent : UiIntent {
    /** The ads library was asked for the ad. It may still load for a while. */
    data object AdRequested : SplashIntent

    /** The ad covers the screen now, for as long as the user keeps it open. */
    data object AdShown : SplashIntent

    /** The user closed the ad, or it could not be shown. */
    data object AdFinished : SplashIntent
}

sealed interface SplashEffect : UiEffect {
    /** The screen shows the ad, because the ads library needs an Activity, and reports back with intents. */
    data class ShowAd(val format: SplashAdFormat) : SplashEffect

    data object NavigateNext : SplashEffect
}
