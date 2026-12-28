package pion.tech.composebase.feature.splash

import app.cash.turbine.TurbineTestContext
import app.cash.turbine.test
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import pion.tech.composebase.domain.model.SplashAdFormat
import pion.tech.composebase.domain.usecase.AwaitSplashAdFormatUseCase
import pion.tech.composebase.domain.usecase.ObserveIsPremiumUseCase
import pion.tech.composebase.feature.splash.SplashViewModel.Companion.ADS_READY_TIMEOUT
import pion.tech.composebase.feature.splash.SplashViewModel.Companion.AD_CALLBACK_TIMEOUT
import pion.tech.composebase.feature.splash.SplashViewModel.Companion.MIN_DURATION
import pion.tech.composebase.testing.FakeAdsRepository
import pion.tech.composebase.testing.FakePremiumStatusRepository
import pion.tech.composebase.testing.MainDispatcherRule
import java.io.IOException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class SplashViewModelTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val ads = FakeAdsRepository()

    private fun viewModel() =
        SplashViewModel(AwaitSplashAdFormatUseCase(ads, ObserveIsPremiumUseCase(FakePremiumStatusRepository())))

    private fun TestScope.passTime(duration: Duration) {
        advanceTimeBy(duration)
        runCurrent()
    }

    /** Passes the logo time and takes the ad request. */
    private suspend fun TurbineTestContext<SplashEffect>.awaitAd(scope: TestScope) {
        scope.passTime(MIN_DURATION)
        assertEquals(SplashEffect.ShowAd(SplashAdFormat.APP_OPEN), awaitItem())
    }

    private fun showsAppOpen() {
        ads.splashAdFormat = CompletableDeferred(SplashAdFormat.APP_OPEN)
    }

    @Test
    fun `without an ad it leaves after the minimum duration`() = runTest {
        viewModel().effects.test {
            passTime(MIN_DURATION - 1.milliseconds)
            expectNoEvents()

            passTime(1.milliseconds)
            assertEquals(SplashEffect.NavigateNext, awaitItem())
            passTime(LONG_TIME)
            expectNoEvents()
        }
    }

    @Test
    fun `it shows the format of the config`() = runTest {
        SplashAdFormat.entries.forEach { format ->
            ads.splashAdFormat = CompletableDeferred(format)
            viewModel().effects.test {
                passTime(MIN_DURATION - 1.milliseconds)
                expectNoEvents()

                passTime(1.milliseconds)
                assertEquals(SplashEffect.ShowAd(format), awaitItem())
                expectNoEvents()
            }
        }
    }

    @Test
    fun `a slow library still gets its ad`() = runTest {
        ads.splashAdFormat = CompletableDeferred()
        viewModel().effects.test {
            passTime(10.seconds)
            expectNoEvents()

            ads.splashAdFormat.complete(SplashAdFormat.APP_OPEN)
            runCurrent()
            assertEquals(SplashEffect.ShowAd(SplashAdFormat.APP_OPEN), awaitItem())
        }
    }

    @Test
    fun `it stops waiting for the library`() = runTest {
        ads.splashAdFormat = CompletableDeferred()
        viewModel().effects.test {
            passTime(ADS_READY_TIMEOUT - 1.milliseconds)
            expectNoEvents()

            passTime(1.milliseconds)
            assertEquals(SplashEffect.NavigateNext, awaitItem())
            ads.splashAdFormat.complete(SplashAdFormat.APP_OPEN)
            passTime(LONG_TIME)
            expectNoEvents()
        }
    }

    @Test
    fun `a closed or failed ad leaves at once`() = runTest {
        showsAppOpen()
        val viewModel = viewModel()
        viewModel.effects.test {
            awaitAd(this@runTest)
            viewModel.onIntent(SplashIntent.AdLoadStarted(SplashAdFormat.APP_OPEN))
            viewModel.onIntent(SplashIntent.AdClosedOrFailed(SplashAdFormat.APP_OPEN))
            assertEquals(SplashEffect.NavigateNext, awaitItem())
        }
    }

    @Test
    fun `a silent ad does not block the app`() = runTest {
        showsAppOpen()
        val viewModel = viewModel()
        viewModel.effects.test {
            awaitAd(this@runTest)
            viewModel.onIntent(SplashIntent.AdLoadStarted(SplashAdFormat.APP_OPEN))
            passTime(AD_CALLBACK_TIMEOUT - 1.milliseconds)
            expectNoEvents()

            passTime(1.milliseconds)
            assertEquals(SplashEffect.NavigateNext, awaitItem())
        }
    }

    @Test
    fun `a visible ad has no time limit`() = runTest {
        showsAppOpen()
        val viewModel = viewModel()
        viewModel.effects.test {
            awaitAd(this@runTest)
            viewModel.onIntent(SplashIntent.AdLoadStarted(SplashAdFormat.APP_OPEN))
            viewModel.onIntent(SplashIntent.AdOpened(SplashAdFormat.APP_OPEN))
            passTime(LONG_TIME)
            expectNoEvents()

            viewModel.onIntent(SplashIntent.AdClosedOrFailed(SplashAdFormat.APP_OPEN))
            assertEquals(SplashEffect.NavigateNext, awaitItem())
        }
    }

    @Test
    fun `late and repeated callbacks are ignored`() = runTest {
        showsAppOpen()
        val viewModel = viewModel()
        viewModel.effects.test {
            awaitAd(this@runTest)
            viewModel.onIntent(SplashIntent.AdLoadStarted(SplashAdFormat.APP_OPEN))
            passTime(AD_CALLBACK_TIMEOUT)
            assertEquals(SplashEffect.NavigateNext, awaitItem())

            viewModel.onIntent(SplashIntent.AdOpened(SplashAdFormat.APP_OPEN))
            viewModel.onIntent(SplashIntent.AdClosedOrFailed(SplashAdFormat.APP_OPEN))
            viewModel.onIntent(SplashIntent.AdClosedOrFailed(SplashAdFormat.APP_OPEN))
            passTime(LONG_TIME)
            expectNoEvents()
        }
    }

    @Test
    fun `an ad waiting for the app to return is kept`() = runTest {
        showsAppOpen()
        viewModel().effects.test {
            awaitAd(this@runTest)
            passTime(LONG_TIME)
            expectNoEvents()
        }
    }

    @Test
    fun `a failing config does not block the app`() = runTest {
        ads.splashAdFormat = CompletableDeferred<SplashAdFormat?>().apply { completeExceptionally(IOException()) }
        viewModel().effects.test {
            passTime(MIN_DURATION)
            assertEquals(SplashEffect.NavigateNext, awaitItem())
            passTime(LONG_TIME)
            expectNoEvents()
        }
    }

    private companion object {
        val LONG_TIME = 60.seconds
    }
}
