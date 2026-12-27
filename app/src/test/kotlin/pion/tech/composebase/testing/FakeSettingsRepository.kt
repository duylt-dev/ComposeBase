package pion.tech.composebase.testing

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import pion.tech.composebase.domain.model.ThemeMode
import pion.tech.composebase.domain.repository.SettingsRepository

class FakeSettingsRepository : SettingsRepository {
    val themeMode = MutableStateFlow(ThemeMode.SYSTEM)
    var writeError: Throwable? = null

    override fun observeThemeMode(): Flow<ThemeMode> = themeMode
    override suspend fun setThemeMode(mode: ThemeMode) {
        writeError?.let { throw it }
        themeMode.value = mode
    }
}
