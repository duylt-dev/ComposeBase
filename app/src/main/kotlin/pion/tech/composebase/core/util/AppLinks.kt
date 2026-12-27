package pion.tech.composebase.core.util

import androidx.compose.ui.platform.UriHandler
import timber.log.Timber

/** Placeholders. Replace them with the pages of the new app before the first release. */
object AppLinks {
    const val PRIVACY_POLICY = "https://example.com/privacy-policy"
    const val TERMS = "https://example.com/terms"
}

/** False when no app on the device can open [url]; `openUri` alone would crash. */
fun UriHandler.tryOpenUri(url: String): Boolean = try {
    openUri(url)
    true
} catch (exception: IllegalArgumentException) {
    Timber.w(exception)
    false
}
