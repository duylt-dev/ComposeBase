package pion.tech.composebase.feature.splash

import app.cash.turbine.test
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import pion.tech.composebase.domain.usecase.AwaitSplashAdFormatUseCase
import pion.tech.composebase.domain.usecase.ObserveIsPremiumUseCase
import pion.tech.composebase.feature.splash.SplashViewModel.Companion.MIN_DURATION
import pion.tech.composebase.testing.FakeAdsRepository
import pion.tech.composebase.testing.FakePremiumStatusRepository
import pion.tech.composebase.testing.MainDispatcherRule

@OptIn(ExperimentalCoroutinesApi::class)
class SplashPremiumTest {

    @get:Rule val mainDispatcher = MainDispatcherRule()

    /** The ads library is never ready, so only the Premium check can end the wait early. */
    @Test
    fun `a Premium user waits for the logo only`() = runTest {
        val ads = FakeAdsRepository().apply { splashAdFormat = CompletableDeferred() }
        val observeIsPremium = ObserveIsPremiumUseCase(FakePremiumStatusRepository(isPremium = true))

        SplashViewModel(AwaitSplashAdFormatUseCase(ads, observeIsPremium)).effects.test {
            advanceTimeBy(MIN_DURATION)
            runCurrent()
            assertEquals(SplashEffect.NavigateNext, expectMostRecentItem())
        }
    }
}
