package pion.tech.composebase.data.repository

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import pion.tech.composebase.domain.model.AppLanguage
import pion.tech.composebase.domain.repository.LanguageRepository
import javax.inject.Inject

/**
 * AppCompat stores the choice itself: in the system from Android 13, in its own file below that.
 * It works only because MainActivity is an AppCompatActivity.
 */
internal class LanguageRepositoryImpl @Inject constructor() : LanguageRepository {

    override fun getLanguages(): List<AppLanguage> = SUPPORTED_LANGUAGES

    override fun getSelectedTag(): String? {
        val language = AppCompatDelegate.getApplicationLocales()[0]?.language
        return SUPPORTED_LANGUAGES.find { it.tag == language }?.tag
    }

    override suspend fun setLanguage(tag: String) = withContext(Dispatchers.Main.immediate) {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
    }
}
