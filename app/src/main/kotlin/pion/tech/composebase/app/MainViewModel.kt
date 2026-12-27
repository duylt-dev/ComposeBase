package pion.tech.composebase.app

import pion.tech.composebase.core.mvi.MviViewModel
import pion.tech.composebase.domain.model.ThemeMode
import pion.tech.composebase.domain.usecase.ObserveThemeModeUseCase

class MainViewModel(
    observeThemeMode: ObserveThemeModeUseCase,
) : MviViewModel<MainState, MainIntent, MainEffect>(MainState()) {

    init {
        // Without a fallback a read failure would leave the splash screen up forever.
        launchSafely(onError = { setState { copy(themeMode = ThemeMode.SYSTEM) } }) {
            observeThemeMode().collect { setState { copy(themeMode = it) } }
        }
    }

    override fun onIntent(intent: MainIntent) = Unit
}
