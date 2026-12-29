package pion.tech.composebase.feature.onboarding

import dagger.hilt.android.lifecycle.HiltViewModel
import pion.tech.composebase.core.mvi.MviViewModel
import pion.tech.composebase.domain.model.OnboardingAds
import pion.tech.composebase.domain.usecase.AwaitOnboardingAdsUseCase
import javax.inject.Inject

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val awaitOnboardingAds: AwaitOnboardingAdsUseCase,
) : MviViewModel<OnboardingState, OnboardingIntent, OnboardingEffect>(OnboardingState()) {

    init {
        launchSafely { showAdsWhenAllowed() }
    }

    override fun onIntent(intent: OnboardingIntent) {
        when (intent) {
            is OnboardingIntent.PageShown -> setState { copy(currentPage = intent.page) }
            OnboardingIntent.NextClicked -> scrollTo(currentState.pages.firstOrNull { it > currentState.currentPage })
            OnboardingIntent.BackClicked -> scrollTo(currentState.pages.lastOrNull { it < currentState.currentPage })
            is OnboardingIntent.AdClicked -> replaceAd(intent.page)
            is OnboardingIntent.AdClosedOrFailed ->
                setState { copy(closedOrFailedAds = closedOrFailedAds + intent.placement) }
        }
    }

    /** The pages never wait for this: the consent form may stay open for as long as the user likes. */
    private suspend fun showAdsWhenAllowed() {
        val allowedAds = awaitOnboardingAds()
        setState { copy(ads = allowedAds.withoutPagesBefore(currentPage)) }
        with(currentState.ads) { listOfNotNull(page3, fullScreen1, fullScreen2) }
            .forEach { sendEffect(OnboardingEffect.PreloadAd(it.first)) }
        if (allowedAds.hasIapCloseAd) sendEffect(OnboardingEffect.PreloadIapCloseAd)
    }

    /** At most once per page. An ad that has no replacement stays. */
    private fun replaceAd(page: OnboardingPage) {
        if (currentState.ads.of(page)?.replacement == null) return
        setState { copy(pagesWithReplacedAd = pagesWithReplacedAd + page) }
    }

    private fun scrollTo(page: OnboardingPage?) {
        if (page != null) sendEffect(OnboardingEffect.ScrollToPage(page))
    }
}

/** A page added before [currentPage] would move the user, so its ad is given up. */
private fun OnboardingAds.withoutPagesBefore(currentPage: OnboardingPage) =
    copy(
        fullScreen1 = fullScreen1.takeIf { currentPage < OnboardingPage.FULL_SCREEN_AD_1 },
        fullScreen2 = fullScreen2.takeIf { currentPage < OnboardingPage.FULL_SCREEN_AD_2 },
    )
