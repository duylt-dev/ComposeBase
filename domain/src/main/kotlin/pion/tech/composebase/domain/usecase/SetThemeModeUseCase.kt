package pion.tech.composebase.domain.usecase

import javax.inject.Inject
import pion.tech.composebase.domain.model.ThemeMode
import pion.tech.composebase.domain.repository.SettingsRepository

class SetThemeModeUseCase @Inject constructor(private val repository: SettingsRepository) {
    suspend operator fun invoke(mode: ThemeMode) = repository.setThemeMode(mode)
}
