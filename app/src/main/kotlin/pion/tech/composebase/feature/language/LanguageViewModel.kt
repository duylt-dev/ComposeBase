package pion.tech.composebase.feature.language

import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapNotNull
import pion.tech.composebase.core.mvi.MviViewModel
import pion.tech.composebase.domain.model.LanguageDialog
import pion.tech.composebase.domain.usecase.AwaitLanguageAdsUseCase
import pion.tech.composebase.domain.usecase.AwaitLanguageDialogUseCase
import pion.tech.composebase.domain.usecase.AwaitOnboardingAdsUseCase
import pion.tech.composebase.domain.usecase.GetLanguagesUseCase
import pion.tech.composebase.domain.usecase.GetSelectedLanguageUseCase
import pion.tech.composebase.domain.usecase.SetLanguageUseCase
import javax.inject.Inject

@HiltViewModel
class LanguageViewModel @Inject constructor(
    getLanguages: GetLanguagesUseCase,
    getSelectedLanguage: GetSelectedLanguageUseCase,
    private val setLanguage: SetLanguageUseCase,
    private val awaitLanguageAds: AwaitLanguageAdsUseCase,
    private val awaitLanguageDialog: AwaitLanguageDialogUseCase,
    private val awaitOnboardingAds: AwaitOnboardingAdsUseCase,
) : MviViewModel<LanguageState, LanguageIntent, LanguageEffect>(LanguageState()) {

    private var isOpeningFlowStarted = false

    init {
        setState { copy(languages = getLanguages(), selectedTag = getSelectedLanguage()) }
        launchSafely { showAdsWhenAllowed() }
    }

    override fun onIntent(intent: LanguageIntent) {
        when (intent) {
            LanguageIntent.OpeningFlowStarted -> startOpeningFlow()
            is LanguageIntent.LanguageClicked -> setState { copy(selectedTag = intent.tag, hasReplacedAds = true) }
            LanguageIntent.ContinueClicked -> openDialogOrSave()
            LanguageIntent.DialogConfirmed -> save()
            LanguageIntent.DialogDismissed -> setState { copy(isDialogOpen = false) }
            LanguageIntent.BackClicked -> sendEffect(LanguageEffect.NavigateBack)
            LanguageIntent.AdClicked -> setState { copy(hasReplacedAds = true) }
            is LanguageIntent.AdClosedOrFailed ->
                setState { copy(closedOrFailedAds = closedOrFailedAds + intent.placement) }
        }
    }

    /** The list never waits for this: the consent form may stay open for as long as the user likes. */
    private suspend fun showAdsWhenAllowed() {
        val ads = awaitLanguageAds()
        setState { copy(ads = ads) }
        ads.top?.replacement?.let { sendEffect(LanguageEffect.PreloadAd(it)) }
    }

    /** Without this, as from Settings, there is no dialog and nothing is preloaded for onboarding. */
    private fun startOpeningFlow() {
        if (isOpeningFlowStarted) return
        isOpeningFlowStarted = true
        launchSafely {
            val dialog = awaitLanguageDialog()
            setState { copy(dialog = dialog) }
            if (dialog == null) preloadOnboardingAds(includesFullScreenAds = false)
        }
        launchSafely { sendEffect(LanguageEffect.PreloadAd(state.mapNotNull { it.confirmAd }.first())) }
    }

    private fun openDialogOrSave() {
        if (!currentState.canContinue || currentState.isDialogOpen) return
        val dialog = currentState.dialog ?: return save()
        setState { copy(isDialogOpen = true) }
        launchSafely { preloadOnboardingAds(includesFullScreenAds = true) }
        if (dialog is LanguageDialog.Change) {
            launchSafely {
                delay(dialog.duration)
                save()
            }
        }
    }

    /** Only an open dialog gives the full-screen ads time to load. Otherwise onboarding requests them itself. */
    private suspend fun preloadOnboardingAds(includesFullScreenAds: Boolean) {
        val ads = awaitOnboardingAds()
        val fullScreenAds = if (includesFullScreenAds) listOf(ads.fullScreen1, ads.fullScreen2) else emptyList()
        (listOf(ads.page1) + fullScreenAds).filterNotNull().forEach { sendEffect(LanguageEffect.PreloadAd(it.first)) }
    }

    /**
     * Saving recreates the Activity. The effect may be sent while no screen is listening; it waits in
     * the channel and the new screen receives it. Until then [LanguageState.isSaving] keeps the ads away.
     */
    private fun save() {
        val tag = currentState.selectedTag
        if (tag == null || !currentState.canContinue) return
        setState { copy(isSaving = true, isDialogOpen = false) }
        launchSafely(onError = { setState { copy(isSaving = false) } }) {
            setLanguage(tag)
            sendEffect(LanguageEffect.NavigateNext)
        }
    }
}
