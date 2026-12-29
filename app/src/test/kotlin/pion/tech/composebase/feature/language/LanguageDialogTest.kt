package pion.tech.composebase.feature.language

import app.cash.turbine.test
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import pion.tech.composebase.domain.model.AdPlacements.FULL_SCREEN_1_FIRST
import pion.tech.composebase.domain.model.AdPlacements.FULL_SCREEN_2_FIRST
import pion.tech.composebase.domain.model.AdPlacements.LANGUAGE_CONFIRM
import pion.tech.composebase.domain.model.AdPlacements.ONBOARDING_1_FIRST
import pion.tech.composebase.domain.model.LanguageDialog
import pion.tech.composebase.domain.model.LanguageDialogFlags
import pion.tech.composebase.testing.FakeAdsRepository
import pion.tech.composebase.testing.FakeAdsRepository.Companion.ONBOARDING_CONFIGS
import pion.tech.composebase.testing.FakeLanguageRepository
import pion.tech.composebase.testing.MainDispatcherRule
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class LanguageDialogTest {

    @get:Rule val mainDispatcher = MainDispatcherRule()

    private val languages = FakeLanguageRepository("en")
    private val ads = FakeAdsRepository(ONBOARDING_CONFIGS + "language_confirm")
    private val confirm = LanguageDialogFlags(isConfirmOn = true)
    private val change = LanguageDialogFlags(isChangeOn = true, changeDuration = 5.seconds)
    private val allOnboardingPreloads =
        listOf(ONBOARDING_1_FIRST, FULL_SCREEN_1_FIRST, FULL_SCREEN_2_FIRST).map(LanguageEffect::PreloadAd)

    private fun openingFlow(flags: LanguageDialogFlags, isPremium: Boolean = false): LanguageViewModel {
        ads.languageDialogFlags = CompletableDeferred(flags)
        return createLanguageViewModel(languages, ads, isPremium).apply { onIntent(LanguageIntent.OpeningFlowStarted) }
    }

    @Test
    fun `confirm preloads its ad for the saved language, then the onboarding ads, then saves`() = runTest {
        val viewModel = openingFlow(confirm)
        viewModel.effects.test {
            assertEquals(LanguageEffect.PreloadAd(LANGUAGE_CONFIRM), awaitItem())

            viewModel.onIntent(LanguageIntent.ContinueClicked)
            assertEquals(LanguageDialog.Confirm, viewModel.state.value.visibleDialog)
            assertEquals(allOnboardingPreloads, List(3) { awaitItem() })
            assertEquals(0, languages.saveCount)

            viewModel.onIntent(LanguageIntent.DialogConfirmed)
            assertEquals(LanguageEffect.NavigateNext, awaitItem())
        }
        assertEquals(1, languages.saveCount)
    }

    @Test
    fun `dismissing confirm stays on the screen`() {
        val viewModel = openingFlow(confirm)
        viewModel.onIntent(LanguageIntent.ContinueClicked)
        viewModel.onIntent(LanguageIntent.DialogDismissed)

        assertNull(viewModel.state.value.visibleDialog)
        assertEquals(0, languages.saveCount)
        assertTrue(viewModel.state.value.canContinue)
    }

    @Test
    fun `change saves once, exactly when its time is over`() = runTest {
        val viewModel = openingFlow(change)
        repeat(3) { viewModel.onIntent(LanguageIntent.ContinueClicked) }

        advanceTimeBy(5.seconds)
        assertEquals(0, languages.saveCount)
        runCurrent()
        assertEquals(1, languages.saveCount)
    }

    @Test
    fun `a failed save closes the dialog and can be tried again`() {
        languages.saveResult = CompletableDeferred<Unit>().apply { completeExceptionally(IllegalStateException()) }
        val viewModel = openingFlow(confirm)
        viewModel.onIntent(LanguageIntent.ContinueClicked)
        viewModel.onIntent(LanguageIntent.DialogConfirmed)

        assertNull(viewModel.state.value.visibleDialog)
        assertTrue(viewModel.state.value.canContinue)
    }

    @Test
    fun `without a dialog only the first onboarding ad is preloaded, once`() = runTest {
        val viewModel = openingFlow(LanguageDialogFlags())
        viewModel.effects.test {
            viewModel.onIntent(LanguageIntent.OpeningFlowStarted)
            assertEquals(LanguageEffect.PreloadAd(ONBOARDING_1_FIRST), awaitItem())
            viewModel.onIntent(LanguageIntent.ContinueClicked)
            assertEquals(LanguageEffect.NavigateNext, awaitItem())
        }
    }

    @Test
    fun `flags that are not ready do not hold the save`() {
        ads.languageDialogFlags = CompletableDeferred()
        val viewModel = createLanguageViewModel(languages, ads)
        viewModel.onIntent(LanguageIntent.OpeningFlowStarted)
        viewModel.onIntent(LanguageIntent.ContinueClicked)
        assertEquals(1, languages.saveCount)
    }

    @Test
    fun `no dialog and no onboarding preload from Settings or for Premium users`() = runTest {
        ads.languageDialogFlags = CompletableDeferred(confirm)
        val fromSettings = createLanguageViewModel(languages, ads)
        listOf(fromSettings, openingFlow(confirm, isPremium = true)).forEach { viewModel ->
            viewModel.effects.test {
                viewModel.onIntent(LanguageIntent.ContinueClicked)
                assertEquals(LanguageEffect.NavigateNext, awaitItem())
                expectNoEvents()
            }
        }
    }
}
