package pion.tech.composebase.feature.splash

import pion.tech.composebase.core.mvi.UiEffect
import pion.tech.composebase.core.mvi.UiIntent
import pion.tech.composebase.core.mvi.UiState

/** Nothing on this screen changes. Add fields when it shows real loading progress. */
data class SplashState(val isLoading: Boolean = true) : UiState

sealed interface SplashIntent : UiIntent

sealed interface SplashEffect : UiEffect {
    data object NavigateNext : SplashEffect
}
