package pion.tech.composebase.domain.usecase

import kotlinx.coroutines.flow.first
import pion.tech.composebase.domain.model.AdPlacements.LANGUAGE_BOTTOM_FIRST
import pion.tech.composebase.domain.model.AdPlacements.LANGUAGE_BOTTOM_REPLACEMENT
import pion.tech.composebase.domain.model.AdPlacements.LANGUAGE_CONFIRM
import pion.tech.composebase.domain.model.AdPlacements.LANGUAGE_TOP_FIRST
import pion.tech.composebase.domain.model.AdPlacements.LANGUAGE_TOP_REPLACEMENT
import pion.tech.composebase.domain.model.LanguageAds
import pion.tech.composebase.domain.repository.AdsRepository
import javax.inject.Inject

/**
 * Decides which ads the language screen may use, for the preload on the splash and for the screen itself.
 * Suspends for as long as [AdsRepository.awaitAdsAllowed], so run it beside the work the user waits for.
 */
class AwaitLanguageAdsUseCase @Inject constructor(
    private val repository: AdsRepository,
    private val observeIsPremium: ObserveIsPremiumUseCase,
) {
    suspend operator fun invoke(): LanguageAds {
        if (observeIsPremium().first() || !repository.awaitAdsAllowed()) return LanguageAds()
        return LanguageAds(
            top = repository.adWithReplacement(LANGUAGE_TOP_FIRST, LANGUAGE_TOP_REPLACEMENT),
            bottom = repository.adWithReplacement(LANGUAGE_BOTTOM_FIRST, LANGUAGE_BOTTOM_REPLACEMENT),
            confirm = LANGUAGE_CONFIRM.takeIf { repository.isAdOn(it.configName) },
        )
    }
}
