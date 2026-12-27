package pion.tech.composebase.domain.repository

import pion.tech.composebase.domain.model.AppLanguage

interface LanguageRepository {
    fun getLanguages(): List<AppLanguage>

    /** The tag the user picked, or null while the app still follows the system language. */
    fun getSelectedTag(): String?

    /** Saves [tag] and applies it. The Activity is recreated in the new language. */
    suspend fun setLanguage(tag: String)
}
