package pion.tech.composebase.feature.language

import pion.tech.composebase.core.mvi.UiEffect
import pion.tech.composebase.core.mvi.UiIntent
import pion.tech.composebase.core.mvi.UiState
import pion.tech.composebase.domain.model.AdWithReplacement
import pion.tech.composebase.domain.model.AppLanguage
import pion.tech.composebase.domain.model.LanguageAds
import pion.tech.composebase.domain.model.NativeAdPlacement

data class LanguageState(
    val languages: List<AppLanguage> = emptyList(),
    /** Null until the user picks one for the first time. */
    val selectedTag: String? = null,
    /** Stays true after a successful save, until the screen is gone. */
    val isSaving: Boolean = false,
    val ads: LanguageAds = LanguageAds(),
    val hasReplacedAds: Boolean = false,
    val closedOrFailedAds: List<NativeAdPlacement> = emptyList(),
) : UiState {
    val canContinue: Boolean get() = selectedTag != null && !isSaving

    val topAd: NativeAdPlacement?
        get() = ads.top.currentAd()

    val bottomAd: NativeAdPlacement?
        get() = ads.bottom.currentAd()

    /** None while saving: that restarts the Activity, and an ad requested now would never be seen. */
    private fun AdWithReplacement?.currentAd(): NativeAdPlacement? {
        val placement = if (hasReplacedAds) this?.replacement else this?.first
        return placement?.takeUnless { isSaving || it in closedOrFailedAds }
    }
}

sealed interface LanguageIntent : UiIntent {
    data class LanguageClicked(val tag: String) : LanguageIntent
    data object ContinueClicked : LanguageIntent
    data object BackClicked : LanguageIntent

    data object AdClicked : LanguageIntent

    /** [placement] failed to load, or the library closed it after a tap. */
    data class AdClosedOrFailed(val placement: NativeAdPlacement) : LanguageIntent
}

sealed interface LanguageEffect : UiEffect {
    data object NavigateNext : LanguageEffect
    data object NavigateBack : LanguageEffect

    /** Requests an ad that this screen shows later. */
    data class PreloadAd(val placement: NativeAdPlacement) : LanguageEffect
}
