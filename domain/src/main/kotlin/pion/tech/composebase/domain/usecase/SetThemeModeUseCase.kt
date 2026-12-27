package pion.tech.composebase.domain.usecase

import pion.tech.composebase.domain.model.ThemeMode
import pion.tech.composebase.domain.repository.SettingsRepository

class SetThemeModeUseCase(private val repository: SettingsRepository) {
    suspend operator fun invoke(mode: ThemeMode) = repository.setThemeMode(mode)
}
