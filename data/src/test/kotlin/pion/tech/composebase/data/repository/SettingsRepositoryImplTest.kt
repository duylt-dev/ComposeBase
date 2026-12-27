package pion.tech.composebase.data.repository

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import pion.tech.composebase.domain.model.ThemeMode
import java.io.File

class SettingsRepositoryImplTest {

    @get:Rule
    val folder = TemporaryFolder()

    private fun TestScope.dataStore() = PreferenceDataStoreFactory.create(scope = backgroundScope) {
        File(folder.root, "settings.preferences_pb")
    }

    @Test
    fun `theme defaults to system and is updated by a write`() = runTest {
        val repository = SettingsRepositoryImpl(dataStore())
        assertEquals(ThemeMode.SYSTEM, repository.observeThemeMode().first())

        repository.setThemeMode(ThemeMode.DARK)

        assertEquals(ThemeMode.DARK, repository.observeThemeMode().first())
    }

    @Test
    fun `an unknown stored value falls back to system`() = runTest {
        val store = dataStore()
        store.edit { it[stringPreferencesKey("theme_mode")] = "REMOVED_MODE" }

        assertEquals(ThemeMode.SYSTEM, SettingsRepositoryImpl(store).observeThemeMode().first())
    }
}
