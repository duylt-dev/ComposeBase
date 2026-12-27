package pion.tech.composebase.feature.settings

import dagger.hilt.android.lifecycle.HiltViewModel
import pion.tech.composebase.core.mvi.MviViewModel
import pion.tech.composebase.domain.model.ThemeMode
import pion.tech.composebase.domain.model.toAppError
import pion.tech.composebase.domain.usecase.ObserveThemeModeUseCase
import pion.tech.composebase.domain.usecase.SetThemeModeUseCase
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    observeThemeMode: ObserveThemeModeUseCase,
    private val setThemeMode: SetThemeModeUseCase,
) : MviViewModel<SettingsState, SettingsIntent, SettingsEffect>(SettingsState()) {

    init {
        launchSafely(onError = ::showError) {
            observeThemeMode().collect { setState { copy(themeMode = it) } }
        }
    }

    override fun onIntent(intent: SettingsIntent) {
        when (intent) {
            is SettingsIntent.ThemeModeClicked -> saveThemeMode(intent.mode)
            SettingsIntent.PremiumClicked -> sendEffect(SettingsEffect.NavigateToPremium)
            SettingsIntent.LanguageClicked -> sendEffect(SettingsEffect.NavigateToLanguage)
            SettingsIntent.DeveloperClicked -> setState { copy(dialog = SettingsDialog.DEVELOPER) }
            SettingsIntent.AdvertisementClicked -> setState { copy(dialog = SettingsDialog.ADVERTISEMENT) }
            SettingsIntent.PrivacyPolicyClicked -> sendEffect(SettingsEffect.OpenPrivacyPolicy)
            SettingsIntent.DialogDismissed -> setState { copy(dialog = null) }
            SettingsIntent.BackClicked -> sendEffect(SettingsEffect.NavigateBack)
        }
    }

    /** The state is not touched here: the observed flow emits the saved value. */
    private fun saveThemeMode(mode: ThemeMode) {
        launchSafely(onError = ::showError) { setThemeMode(mode) }
    }

    private fun showError(throwable: Throwable) =
        sendEffect(SettingsEffect.ShowError(throwable.toAppError()))
}
