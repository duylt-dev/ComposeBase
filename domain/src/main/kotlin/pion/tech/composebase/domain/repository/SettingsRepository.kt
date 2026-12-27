package pion.tech.composebase.domain.repository

import kotlinx.coroutines.flow.Flow
import pion.tech.composebase.domain.model.ThemeMode

interface SettingsRepository {
    fun observeThemeMode(): Flow<ThemeMode>

    suspend fun setThemeMode(mode: ThemeMode)
}
