package pion.tech.composebase.domain.usecase

import pion.tech.composebase.domain.model.SplashAdFormat
import pion.tech.composebase.domain.repository.AdsRepository
import javax.inject.Inject

/** Null means no ad. May suspend for as long as [AdsRepository.awaitSplashAdFormat], so give it a time limit. */
class AwaitSplashAdFormatUseCase @Inject constructor(private val repository: AdsRepository) {
    suspend operator fun invoke(): SplashAdFormat? = repository.awaitSplashAdFormat()
}
