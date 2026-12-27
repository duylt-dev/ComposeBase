package pion.tech.composebase.feature.settings

import pion.tech.composebase.core.mvi.UiEffect
import pion.tech.composebase.core.mvi.UiIntent
import pion.tech.composebase.core.mvi.UiState
import pion.tech.composebase.domain.model.AppError
import pion.tech.composebase.domain.model.ThemeMode

enum class SettingsDialog { DEVELOPER, ADVERTISEMENT }

data class SettingsState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dialog: SettingsDialog? = null,
) : UiState

sealed interface SettingsIntent : UiIntent {
    data class ThemeModeClicked(val mode: ThemeMode) : SettingsIntent
    data object PremiumClicked : SettingsIntent
    data object LanguageClicked : SettingsIntent
    data object DeveloperClicked : SettingsIntent
    data object AdvertisementClicked : SettingsIntent
    data object PrivacyPolicyClicked : SettingsIntent
    data object DialogDismissed : SettingsIntent
    data object BackClicked : SettingsIntent
}

sealed interface SettingsEffect : UiEffect {
    data object NavigateBack : SettingsEffect
    data object NavigateToPremium : SettingsEffect
    data object NavigateToLanguage : SettingsEffect
    data object OpenPrivacyPolicy : SettingsEffect
    data class ShowError(val error: AppError) : SettingsEffect
}
