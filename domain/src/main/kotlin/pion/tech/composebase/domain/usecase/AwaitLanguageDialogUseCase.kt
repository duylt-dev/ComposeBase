package pion.tech.composebase.domain.usecase

import kotlinx.coroutines.flow.first
import pion.tech.composebase.domain.model.LanguageDialog
import pion.tech.composebase.domain.repository.AdsRepository
import javax.inject.Inject

/**
 * Decides which dialog opens when the user has picked a language in the opening flow. Null: none.
 * Suspends for as long as [AdsRepository.awaitLanguageDialogFlags].
 */
class AwaitLanguageDialogUseCase @Inject constructor(
    private val repository: AdsRepository,
    private val observeIsPremium: ObserveIsPremiumUseCase,
) {
    suspend operator fun invoke(): LanguageDialog? {
        if (observeIsPremium().first()) return null
        val flags = repository.awaitLanguageDialogFlags()
        return when {
            flags.isConfirmOn -> LanguageDialog.Confirm
            flags.isChangeOn && flags.changeDuration.isPositive() -> LanguageDialog.Change(flags.changeDuration)
            else -> null
        }
    }
}
