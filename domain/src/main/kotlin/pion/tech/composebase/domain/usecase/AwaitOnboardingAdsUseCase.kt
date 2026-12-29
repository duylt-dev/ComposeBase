package pion.tech.composebase.domain.usecase

import kotlinx.coroutines.flow.first
import pion.tech.composebase.domain.model.AdPlacements.FULL_SCREEN_1_FIRST
import pion.tech.composebase.domain.model.AdPlacements.FULL_SCREEN_1_REPLACEMENT
import pion.tech.composebase.domain.model.AdPlacements.FULL_SCREEN_2_FIRST
import pion.tech.composebase.domain.model.AdPlacements.FULL_SCREEN_2_REPLACEMENT
import pion.tech.composebase.domain.model.AdPlacements.IAP_CLOSE_CONFIG
import pion.tech.composebase.domain.model.AdPlacements.ONBOARDING_1_FIRST
import pion.tech.composebase.domain.model.AdPlacements.ONBOARDING_1_REPLACEMENT
import pion.tech.composebase.domain.model.AdPlacements.ONBOARDING_2
import pion.tech.composebase.domain.model.AdPlacements.ONBOARDING_3
import pion.tech.composebase.domain.model.OnboardingAds
import pion.tech.composebase.domain.repository.AdsRepository
import javax.inject.Inject

/**
 * Decides which ads run from the first onboarding page to the paywall: for the preload on the language screen,
 * for the pages, and for the paywall. Suspends for as long as [AdsRepository.awaitAdsAllowed], so run it beside
 * the work the user waits for.
 */
class AwaitOnboardingAdsUseCase @Inject constructor(
    private val repository: AdsRepository,
    private val observeIsPremium: ObserveIsPremiumUseCase,
) {
    suspend operator fun invoke(): OnboardingAds {
        if (observeIsPremium().first() || !repository.awaitAdsAllowed()) return OnboardingAds()
        return OnboardingAds(
            page1 = repository.adWithReplacement(ONBOARDING_1_FIRST, ONBOARDING_1_REPLACEMENT),
            page2 = repository.adWithReplacement(ONBOARDING_2),
            page3 = repository.adWithReplacement(ONBOARDING_3),
            fullScreen1 = repository.adWithReplacement(FULL_SCREEN_1_FIRST, FULL_SCREEN_1_REPLACEMENT),
            fullScreen2 = repository.adWithReplacement(FULL_SCREEN_2_FIRST, FULL_SCREEN_2_REPLACEMENT),
            hasIapCloseAd = repository.isAdOn(IAP_CLOSE_CONFIG),
        )
    }
}
