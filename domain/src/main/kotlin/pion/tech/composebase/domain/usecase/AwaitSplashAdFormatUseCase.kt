package pion.tech.composebase.domain.usecase

import kotlinx.coroutines.flow.first
import pion.tech.composebase.domain.model.SplashAdFormat
import pion.tech.composebase.domain.repository.AdsRepository
import javax.inject.Inject

/**
 * Null means no ad. Premium comes first: those users must not wait for Remote Config and the consent form.
 * May suspend for as long as [AdsRepository.awaitSplashAdFormat], so give it a time limit.
 */
class AwaitSplashAdFormatUseCase @Inject constructor(
    private val repository: AdsRepository,
    private val observeIsPremium: ObserveIsPremiumUseCase,
) {
    suspend operator fun invoke(): SplashAdFormat? =
        if (observeIsPremium().first()) null else repository.awaitSplashAdFormat()
}
