package pion.tech.composebase.feature.language

import dagger.hilt.android.lifecycle.HiltViewModel
import pion.tech.composebase.core.mvi.MviViewModel
import pion.tech.composebase.domain.usecase.AwaitLanguageAdsUseCase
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
) : MviViewModel<LanguageState, LanguageIntent, LanguageEffect>(LanguageState()) {

    init {
        setState { copy(languages = getLanguages(), selectedTag = getSelectedLanguage()) }
        launchSafely { showAdsWhenAllowed() }
    }

    override fun onIntent(intent: LanguageIntent) {
        when (intent) {
            is LanguageIntent.LanguageClicked -> setState { copy(selectedTag = intent.tag, hasReplacedAds = true) }
            LanguageIntent.ContinueClicked -> save()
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

    /**
     * Saving recreates the Activity. The effect may be sent while no screen is listening; it waits in
     * the channel and the new screen receives it. Until then [LanguageState.isSaving] keeps the ads away.
     */
    private fun save() {
        val tag = currentState.selectedTag
        if (tag == null || !currentState.canContinue) return
        setState { copy(isSaving = true) }
        launchSafely(onError = { setState { copy(isSaving = false) } }) {
            setLanguage(tag)
            sendEffect(LanguageEffect.NavigateNext)
        }
    }
}
