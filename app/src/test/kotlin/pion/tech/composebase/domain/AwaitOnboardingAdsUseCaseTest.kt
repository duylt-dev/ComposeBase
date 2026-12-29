package pion.tech.composebase.domain

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import pion.tech.composebase.domain.model.AdPlacements.FULL_SCREEN_1_FIRST
import pion.tech.composebase.domain.model.AdPlacements.FULL_SCREEN_1_REPLACEMENT
import pion.tech.composebase.domain.model.AdPlacements.FULL_SCREEN_2_FIRST
import pion.tech.composebase.domain.model.AdPlacements.FULL_SCREEN_2_REPLACEMENT
import pion.tech.composebase.domain.model.AdPlacements.ONBOARDING_1_FIRST
import pion.tech.composebase.domain.model.AdPlacements.ONBOARDING_1_REPLACEMENT
import pion.tech.composebase.domain.model.AdPlacements.ONBOARDING_2
import pion.tech.composebase.domain.model.AdPlacements.ONBOARDING_3
import pion.tech.composebase.domain.model.AdWithReplacement
import pion.tech.composebase.domain.model.OnboardingAds
import pion.tech.composebase.domain.usecase.AwaitOnboardingAdsUseCase
import pion.tech.composebase.domain.usecase.ObserveIsPremiumUseCase
import pion.tech.composebase.testing.FakeAdsRepository
import pion.tech.composebase.testing.FakeAdsRepository.Companion.ONBOARDING_CONFIGS
import pion.tech.composebase.testing.FakePremiumStatusRepository

class AwaitOnboardingAdsUseCaseTest {
    private suspend fun onboardingAds(configsOn: Set<String>, isAllowed: Boolean = true, isPremium: Boolean = false) =
        AwaitOnboardingAdsUseCase(
            FakeAdsRepository(configsOn).apply { adsAllowed = CompletableDeferred(isAllowed) },
            ObserveIsPremiumUseCase(FakePremiumStatusRepository(isPremium)),
        )()

    @Test
    fun `every place gets its ads`() = runTest {
        val expected =
            OnboardingAds(
                page1 = AdWithReplacement(ONBOARDING_1_FIRST, ONBOARDING_1_REPLACEMENT),
                page2 = AdWithReplacement(ONBOARDING_2, null),
                page3 = AdWithReplacement(ONBOARDING_3, null),
                fullScreen1 = AdWithReplacement(FULL_SCREEN_1_FIRST, FULL_SCREEN_1_REPLACEMENT),
                fullScreen2 = AdWithReplacement(FULL_SCREEN_2_FIRST, FULL_SCREEN_2_REPLACEMENT),
                hasIapCloseAd = true,
            )
        assertEquals(expected, onboardingAds(ONBOARDING_CONFIGS))
    }

    @Test
    fun `no replacement without the first ad`() = runTest {
        assertEquals(OnboardingAds(), onboardingAds(setOf("onboard1.2", "onboardfull1.2", "onboardfull2.2")))
    }

    @Test
    fun `no ads for Premium users or without consent`() = runTest {
        assertEquals(OnboardingAds(), onboardingAds(ONBOARDING_CONFIGS, isPremium = true))
        assertEquals(OnboardingAds(), onboardingAds(ONBOARDING_CONFIGS, isAllowed = false))
    }
}
