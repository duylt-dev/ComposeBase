package pion.tech.composebase.feature.splash

import app.cash.turbine.Event
import app.cash.turbine.test
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import pion.tech.composebase.domain.model.AdPlacements.LANGUAGE_BOTTOM_FIRST
import pion.tech.composebase.domain.model.AdPlacements.LANGUAGE_BOTTOM_REPLACEMENT
import pion.tech.composebase.domain.model.SplashAdFormat
import pion.tech.composebase.domain.usecase.AwaitLanguageAdsUseCase
import pion.tech.composebase.domain.usecase.AwaitSplashAdFormatUseCase
import pion.tech.composebase.domain.usecase.ObserveIsPremiumUseCase
import pion.tech.composebase.feature.splash.SplashViewModel.Companion.MIN_DURATION
import pion.tech.composebase.testing.FakeAdsRepository
import pion.tech.composebase.testing.FakeAdsRepository.Companion.LANGUAGE_CONFIGS
import pion.tech.composebase.testing.FakePremiumStatusRepository
import pion.tech.composebase.testing.MainDispatcherRule
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class SplashLanguageAdsPreloadTest {

    @get:Rule val mainDispatcher = MainDispatcherRule()

    private val ads = FakeAdsRepository(LANGUAGE_CONFIGS)
    private val preload = SplashEffect.PreloadLanguageAds(listOf(LANGUAGE_BOTTOM_FIRST, LANGUAGE_BOTTOM_REPLACEMENT))

    @Test
    fun `the ads are preloaded once, with any splash ad or none`() = runTest {
        listOf(null, SplashAdFormat.APP_OPEN, SplashAdFormat.INTERSTITIAL).forEach { format ->
            ads.splashAdFormat = CompletableDeferred(format)
            val viewModel = createSplashViewModel(ads)
            viewModel.effects.test {
                assertEquals(preload, awaitItem())
                advanceTimeBy(60.seconds)
                format?.let { viewModel.onIntent(SplashIntent.AdClosedOrFailed(it)) }
                runCurrent()
                assertTrue(cancelAndConsumeRemainingEvents().none { it == Event.Item(preload) })
            }
        }
    }

    @Test
    fun `an open consent form holds the preload, not the splash`() = runTest {
        ads.adsAllowed = CompletableDeferred()
        createSplashViewModel(ads).effects.test {
            advanceTimeBy(MIN_DURATION)
            runCurrent()
            assertEquals(SplashEffect.NavigateNext, awaitItem())
            expectNoEvents()
        }
    }

    @Test
    fun `nothing is preloaded when the first ad is off`() = runTest {
        createSplashViewModel(FakeAdsRepository(setOf("language1.2"))).effects.test {
            advanceTimeBy(MIN_DURATION)
            runCurrent()
            assertEquals(SplashEffect.NavigateNext, awaitItem())
        }
    }
}

internal fun createSplashViewModel(ads: FakeAdsRepository, isPremium: Boolean = false): SplashViewModel {
    val observeIsPremium = ObserveIsPremiumUseCase(FakePremiumStatusRepository(isPremium))
    return SplashViewModel(
        AwaitSplashAdFormatUseCase(ads, observeIsPremium),
        AwaitLanguageAdsUseCase(ads, observeIsPremium),
    )
}
