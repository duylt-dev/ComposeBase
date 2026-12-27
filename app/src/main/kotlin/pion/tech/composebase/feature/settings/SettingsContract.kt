package pion.tech.composebase.feature.settings

import pion.tech.composebase.core.mvi.UiEffect
import pion.tech.composebase.core.mvi.UiIntent
import pion.tech.composebase.core.mvi.UiState
import pion.tech.composebase.domain.model.AppError
import pion.tech.composebase.domain.model.ThemeMode

data class SettingsState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
) : UiState

sealed interface SettingsIntent : UiIntent {
    data class ThemeModeClicked(val mode: ThemeMode) : SettingsIntent
    data object BackClicked : SettingsIntent
}

sealed interface SettingsEffect : UiEffect {
    data object NavigateBack : SettingsEffect
    data class ShowError(val error: AppError) : SettingsEffect
}
