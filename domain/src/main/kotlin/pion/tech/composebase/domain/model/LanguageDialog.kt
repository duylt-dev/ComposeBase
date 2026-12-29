package pion.tech.composebase.domain.model

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** What opens between picking a language and leaving the screen. It gives the onboarding ads time to load. */
sealed interface LanguageDialog {
    /** Asks whether the picked language is right. */
    data object Confirm : LanguageDialog

    /** Says that the language is being applied, for exactly [duration]. */
    data class Change(val duration: Duration) : LanguageDialog
}

/** The switches as they are in Remote Config. The defaults apply when a key, or all of Firebase, is missing. */
data class LanguageDialogFlags(
    val isConfirmOn: Boolean = false,
    val isChangeOn: Boolean = false,
    val changeDuration: Duration = 5.seconds,
)
