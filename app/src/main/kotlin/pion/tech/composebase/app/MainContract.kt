package pion.tech.composebase.app

import pion.tech.composebase.core.mvi.UiEffect
import pion.tech.composebase.core.mvi.UiIntent
import pion.tech.composebase.core.mvi.UiState
import pion.tech.composebase.domain.model.ThemeMode

data class MainState(
    /** Null until the saved value is read; the splash screen stays up until then. */
    val themeMode: ThemeMode? = null,
) : UiState

sealed interface MainIntent : UiIntent

sealed interface MainEffect : UiEffect
