package pion.tech.composebase.app

import dagger.hilt.android.lifecycle.HiltViewModel
import pion.tech.composebase.core.mvi.MviViewModel
import pion.tech.composebase.domain.model.ThemeMode
import pion.tech.composebase.domain.usecase.ObserveThemeModeUseCase
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    observeThemeMode: ObserveThemeModeUseCase,
) : MviViewModel<MainState, MainIntent, MainEffect>(MainState()) {

    /** Without the fallback a read failure would leave the system splash screen up forever. */
    init {
        launchSafely(onError = { setState { copy(themeMode = ThemeMode.SYSTEM) } }) {
            observeThemeMode().collect { setState { copy(themeMode = it) } }
        }
    }

    override fun onIntent(intent: MainIntent) = Unit
}
