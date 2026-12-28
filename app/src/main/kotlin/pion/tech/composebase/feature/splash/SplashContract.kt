package pion.tech.composebase.feature.splash

import pion.tech.composebase.core.mvi.UiEffect
import pion.tech.composebase.core.mvi.UiIntent
import pion.tech.composebase.core.mvi.UiState
import pion.tech.composebase.domain.model.NativeAdPlacement
import pion.tech.composebase.domain.model.SplashAdFormat

/** [isLoading] is false once the splash is over. Add fields when it shows real loading progress. */
data class SplashState(val isLoading: Boolean = true) : UiState

/** What just happened to the ad of [format]. */
sealed interface SplashIntent : UiIntent {
    val format: SplashAdFormat

    /** The ads library started to load the ad. It may take a while. */
    data class AdLoadStarted(override val format: SplashAdFormat) : SplashIntent

    /** The ad covers the screen now, for as long as the user keeps it open. */
    data class AdOpened(override val format: SplashAdFormat) : SplashIntent

    /** The user closed the ad, or it could not be shown. */
    data class AdClosedOrFailed(override val format: SplashAdFormat) : SplashIntent
}

sealed interface SplashEffect : UiEffect {
    /** The screen shows the ad, because the ads library needs an Activity, and reports back with intents. */
    data class ShowAd(val format: SplashAdFormat) : SplashEffect

    /** Sent at most once per splash. The ads at the top are left to the language screen. */
    data class PreloadLanguageAds(val placements: List<NativeAdPlacement>) : SplashEffect

    data object NavigateNext : SplashEffect
}
