package pion.tech.composebase.feature.onboarding

import app.cash.turbine.test
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import pion.tech.composebase.domain.model.AdPlacements.FULL_SCREEN_1_FIRST
import pion.tech.composebase.domain.model.AdPlacements.FULL_SCREEN_1_REPLACEMENT
import pion.tech.composebase.domain.model.AdPlacements.FULL_SCREEN_2_FIRST
import pion.tech.composebase.domain.model.AdPlacements.ONBOARDING_3
import pion.tech.composebase.domain.usecase.AwaitOnboardingAdsUseCase
import pion.tech.composebase.domain.usecase.ObserveIsPremiumUseCase
import pion.tech.composebase.feature.onboarding.OnboardingPage.FULL_SCREEN_AD_1
import pion.tech.composebase.feature.onboarding.OnboardingPage.FULL_SCREEN_AD_2
import pion.tech.composebase.feature.onboarding.OnboardingPage.OFFLINE
import pion.tech.composebase.feature.onboarding.OnboardingPage.PERSONAL
import pion.tech.composebase.feature.onboarding.OnboardingPage.PREMIUM
import pion.tech.composebase.feature.onboarding.OnboardingPage.WELCOME
import pion.tech.composebase.testing.FakeAdsRepository
import pion.tech.composebase.testing.FakeAdsRepository.Companion.ONBOARDING_CONFIGS
import pion.tech.composebase.testing.FakePremiumStatusRepository
import pion.tech.composebase.testing.MainDispatcherRule

class OnboardingViewModelTest {

    @get:Rule val mainDispatcher = MainDispatcherRule()

    private val contentAndPremium = listOf(WELCOME, OFFLINE, PERSONAL, PREMIUM)

    private fun viewModel(
        ads: FakeAdsRepository = FakeAdsRepository(ONBOARDING_CONFIGS),
        isPremium: Boolean = false,
    ) =
        OnboardingViewModel(
            AwaitOnboardingAdsUseCase(ads, ObserveIsPremiumUseCase(FakePremiumStatusRepository(isPremium))),
        )

    private val OnboardingViewModel.pages
        get() = state.value.pages

    @Test
    fun `a full-screen page exists only when its first ad is on`() {
        assertEquals(OnboardingPage.entries, viewModel().pages)
        assertEquals(
            listOf(WELCOME, OFFLINE, PERSONAL, FULL_SCREEN_AD_2, PREMIUM),
            viewModel(FakeAdsRepository(ONBOARDING_CONFIGS - "onboardfull1.1")).pages,
        )
        assertEquals(
            listOf(WELCOME, OFFLINE, FULL_SCREEN_AD_1, PERSONAL, PREMIUM),
            viewModel(FakeAdsRepository(ONBOARDING_CONFIGS - "onboardfull2.1")).pages,
        )
    }

    @Test
    fun `Premium users see no ads`() {
        val state = viewModel(isPremium = true).state.value
        assertEquals(contentAndPremium, state.pages)
        assertTrue(state.pages.all { state.adOn(it) == null })
    }

    @Test
    fun `late consent only adds pages after the current one`() {
        val ads = FakeAdsRepository(ONBOARDING_CONFIGS).apply { adsAllowed = CompletableDeferred() }
        val viewModel = viewModel(ads)
        assertEquals(contentAndPremium, viewModel.pages)

        viewModel.onIntent(OnboardingIntent.PageShown(PERSONAL))
        ads.adsAllowed.complete(true)
        assertEquals(listOf(WELCOME, OFFLINE, PERSONAL, FULL_SCREEN_AD_2, PREMIUM), viewModel.pages)
        assertEquals(PERSONAL, viewModel.state.value.currentPage)
    }

    @Test
    fun `a full-screen page that loses its ad is dropped, and next still finds the following page`() = runTest {
        val viewModel = viewModel(FakeAdsRepository(setOf("onboardfull1.1")))
        viewModel.onIntent(OnboardingIntent.PageShown(FULL_SCREEN_AD_1))
        viewModel.onIntent(OnboardingIntent.AdClosedOrFailed(FULL_SCREEN_1_FIRST))
        assertEquals(contentAndPremium, viewModel.pages)

        viewModel.onIntent(OnboardingIntent.NextClicked)
        assertEquals(
            OnboardingEffect.ScrollToPage(PERSONAL),
            viewModel.effects.first { it is OnboardingEffect.ScrollToPage },
        )
    }

    @Test
    fun `a click replaces the ad for good, even when the library closes it at the same time`() {
        val viewModel = viewModel()
        viewModel.onIntent(OnboardingIntent.AdClosedOrFailed(FULL_SCREEN_1_FIRST))
        viewModel.onIntent(OnboardingIntent.AdClicked(FULL_SCREEN_AD_1))
        assertEquals(FULL_SCREEN_1_REPLACEMENT, viewModel.state.value.adOn(FULL_SCREEN_AD_1))

        listOf(PERSONAL, FULL_SCREEN_AD_1).forEach { viewModel.onIntent(OnboardingIntent.PageShown(it)) }
        assertEquals(FULL_SCREEN_1_REPLACEMENT, viewModel.state.value.adOn(FULL_SCREEN_AD_1))

        viewModel.onIntent(OnboardingIntent.AdClosedOrFailed(FULL_SCREEN_1_REPLACEMENT))
        assertFalse(FULL_SCREEN_AD_1 in viewModel.pages)
    }

    @Test
    fun `an ad without a replacement stays after a click`() {
        val viewModel = viewModel()
        viewModel.onIntent(OnboardingIntent.AdClicked(PERSONAL))
        assertEquals(ONBOARDING_3, viewModel.state.value.adOn(PERSONAL))
    }

    @Test
    fun `the ads of later pages are preloaded once`() = runTest {
        viewModel().effects.test {
            listOf(ONBOARDING_3, FULL_SCREEN_1_FIRST, FULL_SCREEN_2_FIRST).forEach {
                assertEquals(OnboardingEffect.PreloadAd(it), awaitItem())
            }
            assertEquals(OnboardingEffect.PreloadIapCloseAd, awaitItem())
            expectNoEvents()
        }
        viewModel(FakeAdsRepository(setOf("onboard1.1"))).effects.test { expectNoEvents() }
    }

    @Test
    fun `next and back skip pages that are not there`() = runTest {
        val viewModel = viewModel(FakeAdsRepository())
        viewModel.effects.test {
            viewModel.onIntent(OnboardingIntent.BackClicked)
            expectNoEvents()

            viewModel.onIntent(OnboardingIntent.PageShown(OFFLINE))
            viewModel.onIntent(OnboardingIntent.NextClicked)
            assertEquals(OnboardingEffect.ScrollToPage(PERSONAL), awaitItem())

            viewModel.onIntent(OnboardingIntent.PageShown(PERSONAL))
            viewModel.onIntent(OnboardingIntent.BackClicked)
            assertEquals(OnboardingEffect.ScrollToPage(OFFLINE), awaitItem())
        }
    }
}
