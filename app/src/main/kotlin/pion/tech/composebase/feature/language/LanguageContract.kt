package pion.tech.composebase.feature.language

import pion.tech.composebase.core.mvi.UiEffect
import pion.tech.composebase.core.mvi.UiIntent
import pion.tech.composebase.core.mvi.UiState
import pion.tech.composebase.domain.model.AppLanguage

data class LanguageState(
    val languages: List<AppLanguage> = emptyList(),
    /** Null until the user picks one for the first time. */
    val selectedTag: String? = null,
    val isSaving: Boolean = false,
) : UiState {
    val canContinue: Boolean get() = selectedTag != null && !isSaving
}

sealed interface LanguageIntent : UiIntent {
    data class LanguageClicked(val tag: String) : LanguageIntent
    data object ContinueClicked : LanguageIntent
    data object BackClicked : LanguageIntent
}

sealed interface LanguageEffect : UiEffect {
    data object NavigateNext : LanguageEffect
    data object NavigateBack : LanguageEffect
}
