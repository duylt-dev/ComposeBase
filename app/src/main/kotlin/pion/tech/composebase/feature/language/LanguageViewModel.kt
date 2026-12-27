package pion.tech.composebase.feature.language

import dagger.hilt.android.lifecycle.HiltViewModel
import pion.tech.composebase.core.mvi.MviViewModel
import pion.tech.composebase.domain.usecase.GetLanguagesUseCase
import pion.tech.composebase.domain.usecase.GetSelectedLanguageUseCase
import pion.tech.composebase.domain.usecase.SetLanguageUseCase
import javax.inject.Inject

@HiltViewModel
class LanguageViewModel @Inject constructor(
    getLanguages: GetLanguagesUseCase,
    getSelectedLanguage: GetSelectedLanguageUseCase,
    private val setLanguage: SetLanguageUseCase,
) : MviViewModel<LanguageState, LanguageIntent, LanguageEffect>(LanguageState()) {

    init {
        setState { copy(languages = getLanguages(), selectedTag = getSelectedLanguage()) }
    }

    override fun onIntent(intent: LanguageIntent) {
        when (intent) {
            is LanguageIntent.LanguageClicked -> setState { copy(selectedTag = intent.tag) }
            LanguageIntent.ContinueClicked -> save()
            LanguageIntent.BackClicked -> sendEffect(LanguageEffect.NavigateBack)
        }
    }

    /**
     * Saving recreates the Activity. The effect may be sent while no screen is listening; it waits in
     * the channel and the new screen receives it.
     */
    private fun save() {
        val tag = currentState.selectedTag
        if (tag == null || !currentState.canContinue) return
        setState { copy(isSaving = true) }
        launchSafely(onError = { setState { copy(isSaving = false) } }) {
            setLanguage(tag)
            setState { copy(isSaving = false) }
            sendEffect(LanguageEffect.NavigateNext)
        }
    }
}
