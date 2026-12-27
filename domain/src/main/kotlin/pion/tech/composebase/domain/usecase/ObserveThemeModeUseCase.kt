package pion.tech.composebase.domain.usecase

import kotlinx.coroutines.flow.Flow
import pion.tech.composebase.domain.model.ThemeMode
import pion.tech.composebase.domain.repository.SettingsRepository
import javax.inject.Inject

class ObserveThemeModeUseCase @Inject constructor(private val repository: SettingsRepository) {
    operator fun invoke(): Flow<ThemeMode> = repository.observeThemeMode()
}
