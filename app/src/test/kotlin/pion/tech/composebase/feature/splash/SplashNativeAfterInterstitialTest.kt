package pion.tech.composebase.feature.splash

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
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
import pion.tech.composebase.core.ads.runOnDestroy
import pion.tech.composebase.domain.model.SplashAdFormat
import pion.tech.composebase.feature.splash.SplashViewModel.Companion.AD_CALLBACK_TIMEOUT
import pion.tech.composebase.feature.splash.SplashViewModel.Companion.MIN_DURATION
import pion.tech.composebase.testing.FakeAdsRepository
import pion.tech.composebase.testing.MainDispatcherRule
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class SplashNativeAfterInterstitialTest {

    @get:Rule val mainDispatcher = MainDispatcherRule()

    private val ads =
        FakeAdsRepository().apply {
            splashAdFormat = CompletableDeferred(SplashAdFormat.INTERSTITIAL)
        }
    private val viewModel by lazy {
        createSplashViewModel(ads)
    }

    private fun TestScope.passTime(duration: Duration) {
        advanceTimeBy(duration)
        runCurrent()
    }

    private suspend fun TurbineTestContext<SplashEffect>.requestInterstitial(scope: TestScope) {
        scope.passTime(MIN_DURATION)
        assertEquals(SplashEffect.ShowAd(SplashAdFormat.INTERSTITIAL), awaitItem())
        viewModel.onIntent(SplashIntent.AdLoadStarted(SplashAdFormat.INTERSTITIAL))
    }

    private suspend fun TurbineTestContext<SplashEffect>.closeInterstitial(scope: TestScope) {
        requestInterstitial(scope)
        viewModel.onIntent(SplashIntent.AdClosedOrFailed(SplashAdFormat.INTERSTITIAL))
        assertEquals(SplashEffect.ShowAd(SplashAdFormat.NATIVE_INTERSTITIAL), awaitItem())
    }

    @Test
    fun `it leaves only after the native ad`() = runTest {
        viewModel.effects.test {
            closeInterstitial(this@runTest)
            viewModel.onIntent(SplashIntent.AdLoadStarted(SplashAdFormat.NATIVE_INTERSTITIAL))
            viewModel.onIntent(SplashIntent.AdOpened(SplashAdFormat.NATIVE_INTERSTITIAL))
            passTime(LONG_TIME)
            expectNoEvents()

            viewModel.onIntent(SplashIntent.AdClosedOrFailed(SplashAdFormat.NATIVE_INTERSTITIAL))
            assertEquals(SplashEffect.NavigateNext, awaitItem())
        }
    }

    @Test
    fun `a native ad opened under the interstitial is not asked for again`() = runTest {
        viewModel.effects.test {
            requestInterstitial(this@runTest)
            viewModel.onIntent(SplashIntent.AdOpened(SplashAdFormat.INTERSTITIAL))
            viewModel.onIntent(SplashIntent.AdLoadStarted(SplashAdFormat.NATIVE_INTERSTITIAL))
            viewModel.onIntent(SplashIntent.AdOpened(SplashAdFormat.NATIVE_INTERSTITIAL))
            viewModel.onIntent(SplashIntent.AdClosedOrFailed(SplashAdFormat.INTERSTITIAL))
            passTime(LONG_TIME)
            expectNoEvents()

            viewModel.onIntent(SplashIntent.AdClosedOrFailed(SplashAdFormat.NATIVE_INTERSTITIAL))
            assertEquals(SplashEffect.NavigateNext, awaitItem())
        }
    }

    @Test
    fun `a repeated callback asks for one native ad`() = runTest {
        viewModel.effects.test {
            closeInterstitial(this@runTest)
            viewModel.onIntent(SplashIntent.AdClosedOrFailed(SplashAdFormat.INTERSTITIAL))
            passTime(LONG_TIME)
            expectNoEvents()
        }
    }

    @Test
    fun `a late interstitial does not bring the native ad over the next screen`() = runTest {
        viewModel.effects.test {
            requestInterstitial(this@runTest)
            passTime(AD_CALLBACK_TIMEOUT)
            assertEquals(SplashEffect.NavigateNext, awaitItem())

            viewModel.onIntent(SplashIntent.AdClosedOrFailed(SplashAdFormat.INTERSTITIAL))
            passTime(LONG_TIME)
            expectNoEvents()
        }
    }

    @Test
    fun `a silent native ad does not block the app`() = runTest {
        viewModel.effects.test {
            closeInterstitial(this@runTest)
            viewModel.onIntent(SplashIntent.AdLoadStarted(SplashAdFormat.NATIVE_INTERSTITIAL))
            passTime(AD_CALLBACK_TIMEOUT - 1.milliseconds)
            expectNoEvents()

            passTime(1.milliseconds)
            assertEquals(SplashEffect.NavigateNext, awaitItem())
        }
    }

    /** The library removes the ad with its activity and reports nothing. */
    @Test
    fun `a rotation while the native ad is open does not block the app`() = runTest {
        val activity =
            object : LifecycleOwner {
                override val lifecycle = LifecycleRegistry.createUnsafe(this)
            }
        activity.lifecycle.currentState = Lifecycle.State.RESUMED
        viewModel.effects.test {
            closeInterstitial(this@runTest)
            viewModel.onIntent(SplashIntent.AdOpened(SplashAdFormat.NATIVE_INTERSTITIAL))
            activity.lifecycle.runOnDestroy {
                viewModel.onIntent(SplashIntent.AdClosedOrFailed(SplashAdFormat.NATIVE_INTERSTITIAL))
            }
            passTime(LONG_TIME)
            expectNoEvents()

            activity.lifecycle.currentState = Lifecycle.State.DESTROYED
            assertEquals(SplashEffect.NavigateNext, awaitItem())
        }
    }

    /** No AdLoadStarted follows: the effect is still waiting for the screen. */
    @Test
    fun `a native ad waiting for the app to return is kept`() = runTest {
        viewModel.effects.test {
            closeInterstitial(this@runTest)
            passTime(LONG_TIME)
            expectNoEvents()
        }
    }

    private companion object {
        val LONG_TIME = 60.seconds
    }
}
