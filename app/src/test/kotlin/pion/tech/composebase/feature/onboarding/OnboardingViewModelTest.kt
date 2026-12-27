package pion.tech.composebase.feature.onboarding

import app.cash.turbine.test
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import pion.tech.composebase.testing.MainDispatcherRule

class OnboardingViewModelTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val viewModel = OnboardingViewModel()

    @Test
    fun `next scrolls forward and leaves from the last page`() = runTest {
        viewModel.effects.test {
            viewModel.onIntent(OnboardingIntent.NextClicked)
            assertEquals(OnboardingEffect.ScrollToPage(1), awaitItem())

            viewModel.onIntent(OnboardingIntent.PageShown(OnboardingPage.entries.lastIndex))
            assertTrue(viewModel.state.value.isLastPage)
            viewModel.onIntent(OnboardingIntent.NextClicked)
            assertEquals(OnboardingEffect.NavigateNext, awaitItem())
        }
    }

    @Test
    fun `back scrolls to the previous page and does nothing on the first`() = runTest {
        viewModel.effects.test {
            viewModel.onIntent(OnboardingIntent.BackClicked)
            expectNoEvents()

            viewModel.onIntent(OnboardingIntent.PageShown(2))
            viewModel.onIntent(OnboardingIntent.BackClicked)
            assertEquals(OnboardingEffect.ScrollToPage(1), awaitItem())
        }
    }
}
