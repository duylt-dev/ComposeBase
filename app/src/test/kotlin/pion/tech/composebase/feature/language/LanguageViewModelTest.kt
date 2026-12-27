package pion.tech.composebase.feature.language

import app.cash.turbine.test
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import pion.tech.composebase.domain.usecase.GetLanguagesUseCase
import pion.tech.composebase.domain.usecase.GetSelectedLanguageUseCase
import pion.tech.composebase.domain.usecase.SetLanguageUseCase
import pion.tech.composebase.testing.FakeLanguageRepository
import pion.tech.composebase.testing.MainDispatcherRule

class LanguageViewModelTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private fun viewModel(repository: FakeLanguageRepository) = LanguageViewModel(
        GetLanguagesUseCase(repository),
        GetSelectedLanguageUseCase(repository),
        SetLanguageUseCase(repository),
    )

    @Test
    fun `nothing is picked on the first open and continue does nothing`() {
        val repository = FakeLanguageRepository()
        val viewModel = viewModel(repository)

        viewModel.onIntent(LanguageIntent.ContinueClicked)

        assertNull(viewModel.state.value.selectedTag)
        assertFalse(viewModel.state.value.canContinue)
        assertEquals(0, repository.saveCount)
    }

    @Test
    fun `the saved language is picked on later opens`() {
        assertEquals("vi", viewModel(FakeLanguageRepository("vi")).state.value.selectedTag)
    }

    @Test
    fun `continue saves the picked language, then navigates`() = runTest {
        val repository = FakeLanguageRepository()
        val viewModel = viewModel(repository)

        viewModel.effects.test {
            viewModel.onIntent(LanguageIntent.LanguageClicked("vi"))
            viewModel.onIntent(LanguageIntent.ContinueClicked)
            assertEquals(LanguageEffect.NavigateNext, awaitItem())
        }
        assertEquals("vi", repository.getSelectedTag())
    }

    @Test
    fun `continue is ignored while saving`() {
        val repository = FakeLanguageRepository("en").apply { saveResult = CompletableDeferred() }
        val viewModel = viewModel(repository)

        repeat(3) { viewModel.onIntent(LanguageIntent.ContinueClicked) }

        assertEquals(1, repository.saveCount)
        assertFalse(viewModel.state.value.canContinue)
    }

    @Test
    fun `a failed save can be tried again`() = runTest {
        val repository = FakeLanguageRepository("en").apply {
            saveResult = CompletableDeferred<Unit>().apply { completeExceptionally(IllegalStateException()) }
        }
        val viewModel = viewModel(repository)

        viewModel.effects.test {
            viewModel.onIntent(LanguageIntent.ContinueClicked)
            expectNoEvents()
        }
        assertTrue(viewModel.state.value.canContinue)
    }
}
