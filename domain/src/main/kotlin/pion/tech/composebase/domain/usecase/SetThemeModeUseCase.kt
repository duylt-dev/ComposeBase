package pion.tech.composebase.domain.usecase

import pion.tech.composebase.domain.model.ThemeMode
import pion.tech.composebase.domain.repository.SettingsRepository
import javax.inject.Inject

class SetThemeModeUseCase @Inject constructor(private val repository: SettingsRepository) {
    suspend operator fun invoke(mode: ThemeMode) = repository.setThemeMode(mode)
}
