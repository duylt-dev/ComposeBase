package pion.tech.composebase.testing

import kotlinx.coroutines.CompletableDeferred
import pion.tech.composebase.domain.model.AppLanguage
import pion.tech.composebase.domain.repository.LanguageRepository

class FakeLanguageRepository(private var selected: String? = null) : LanguageRepository {
    var saveCount = 0
        private set

    /** Replace with an incomplete one to keep the save in flight. */
    var saveResult = CompletableDeferred(Unit)

    override fun getLanguages() = listOf(
        AppLanguage("en", "🇺🇸", "English", "English"),
        AppLanguage("vi", "🇻🇳", "Tiếng Việt", "Vietnamese"),
    )

    override fun getSelectedTag(): String? = selected

    override suspend fun setLanguage(tag: String) {
        saveCount++
        saveResult.await()
        selected = tag
    }
}
