package pion.tech.composebase.feature.language

import pion.tech.composebase.core.mvi.UiEffect
import pion.tech.composebase.core.mvi.UiIntent
import pion.tech.composebase.core.mvi.UiState
import pion.tech.composebase.domain.model.AdWithReplacement
import pion.tech.composebase.domain.model.AppLanguage
import pion.tech.composebase.domain.model.LanguageAds
import pion.tech.composebase.domain.model.LanguageDialog
import pion.tech.composebase.domain.model.NativeAdPlacement
import pion.tech.composebase.domain.model.currentAd

data class LanguageState(
    val languages: List<AppLanguage> = emptyList(),
    /** Null until the user picks one for the first time. */
    val selectedTag: String? = null,
    /** Stays true after a successful save, until the screen is gone. */
    val isSaving: Boolean = false,
    val ads: LanguageAds = LanguageAds(),
    val hasReplacedAds: Boolean = false,
    val closedOrFailedAds: List<NativeAdPlacement> = emptyList(),
    /** What continuing opens. Null: it saves at once, as it always does from Settings. */
    val dialog: LanguageDialog? = null,
    val isDialogOpen: Boolean = false,
) : UiState {
    val canContinue: Boolean get() = selectedTag != null && !isSaving

    val selectedLanguage: AppLanguage?
        get() = languages.find { it.tag == selectedTag }

    val visibleDialog: LanguageDialog?
        get() = dialog.takeIf { isDialogOpen }

    val topAd: NativeAdPlacement?
        get() = ads.top.currentAdUnlessSaving()

    val bottomAd: NativeAdPlacement?
        get() = ads.bottom.currentAdUnlessSaving()

    /** Already set before the dialog opens, so that the ad can be preloaded. */
    val confirmAd: NativeAdPlacement?
        get() =
            ads.confirm.takeIf { dialog == LanguageDialog.Confirm && selectedTag != null && it !in closedOrFailedAds }

    /** None while saving: that restarts the Activity, and an ad requested now would never be seen. */
    private fun AdWithReplacement?.currentAdUnlessSaving(): NativeAdPlacement? =
        if (isSaving) null else currentAd(hasReplacedAds, closedOrFailedAds)
}

sealed interface LanguageIntent : UiIntent {
    /** The screen is a step of the opening flow, not a page of Settings. May be sent again after a restart. */
    data object OpeningFlowStarted : LanguageIntent

    data class LanguageClicked(val tag: String) : LanguageIntent
    data object ContinueClicked : LanguageIntent
    data object BackClicked : LanguageIntent

    data object DialogConfirmed : LanguageIntent

    data object DialogDismissed : LanguageIntent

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
