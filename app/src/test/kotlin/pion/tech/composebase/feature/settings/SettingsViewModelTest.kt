package pion.tech.composebase.feature.settings

import app.cash.turbine.test
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import pion.tech.composebase.domain.model.AppError
import pion.tech.composebase.domain.model.ThemeMode
import pion.tech.composebase.domain.usecase.ObserveThemeModeUseCase
import pion.tech.composebase.domain.usecase.SetThemeModeUseCase
import pion.tech.composebase.testing.FakeSettingsRepository
import pion.tech.composebase.testing.MainDispatcherRule

class SettingsViewModelTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val repository = FakeSettingsRepository()

    private fun viewModel() =
        SettingsViewModel(ObserveThemeModeUseCase(repository), SetThemeModeUseCase(repository))

    @Test
    fun `choosing a theme saves it and updates the state`() {
        val viewModel = viewModel()

        viewModel.onIntent(SettingsIntent.ThemeModeClicked(ThemeMode.DARK))

        assertEquals(ThemeMode.DARK, repository.themeMode.value)
        assertEquals(ThemeMode.DARK, viewModel.state.value.themeMode)
    }

    @Test
    fun `a failed save shows an error and keeps the old theme`() = runTest {
        repository.writeError = IllegalStateException("disk full")
        val viewModel = viewModel()

        viewModel.effects.test {
            viewModel.onIntent(SettingsIntent.ThemeModeClicked(ThemeMode.DARK))
            assertEquals(SettingsEffect.ShowError(AppError.Unknown), awaitItem())
        }
        assertEquals(ThemeMode.SYSTEM, viewModel.state.value.themeMode)
    }

    @Test
    fun `an info row opens its dialog and dismissing closes it`() {
        val viewModel = viewModel()

        viewModel.onIntent(SettingsIntent.DeveloperClicked)
        assertEquals(SettingsDialog.DEVELOPER, viewModel.state.value.dialog)

        viewModel.onIntent(SettingsIntent.DialogDismissed)
        assertEquals(null, viewModel.state.value.dialog)
    }
}
