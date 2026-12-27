package pion.tech.composebase.domain.model

/**
 * A language the user can pick.
 *
 * @property tag BCP 47 tag, and the suffix of its `values-<tag>` folder.
 * @property nativeName the name its speakers use, never translated.
 */
data class AppLanguage(
    val tag: String,
    val flag: String,
    val nativeName: String,
    val englishName: String,
)
