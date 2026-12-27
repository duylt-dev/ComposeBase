package pion.tech.composebase.feature.splash

import app.cash.turbine.test
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import pion.tech.composebase.testing.MainDispatcherRule
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
class SplashViewModelTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    @Test
    fun `the splash leaves once, after its minimum duration`() = runTest {
        val viewModel = SplashViewModel()

        viewModel.effects.test {
            advanceTimeBy(SplashViewModel.MIN_DURATION - 1.milliseconds)
            runCurrent()
            expectNoEvents()

            advanceTimeBy(1.milliseconds)
            runCurrent()
            assertEquals(SplashEffect.NavigateNext, awaitItem())
            expectNoEvents()
        }
    }
}
