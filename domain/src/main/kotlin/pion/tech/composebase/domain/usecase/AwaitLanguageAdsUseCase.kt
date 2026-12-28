package pion.tech.composebase.domain.usecase

import kotlinx.coroutines.flow.first
import pion.tech.composebase.domain.model.AdPlacements
import pion.tech.composebase.domain.model.AdWithReplacement
import pion.tech.composebase.domain.model.LanguageAds
import pion.tech.composebase.domain.model.NativeAdPlacement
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
            top = adWithReplacement(AdPlacements.LANGUAGE_TOP_FIRST, AdPlacements.LANGUAGE_TOP_REPLACEMENT),
            bottom = adWithReplacement(AdPlacements.LANGUAGE_BOTTOM_FIRST, AdPlacements.LANGUAGE_BOTTOM_REPLACEMENT),
        )
    }

    /** A [first] ad that is off turns the whole place off, even when [replacement] is on. */
    private fun adWithReplacement(first: NativeAdPlacement, replacement: NativeAdPlacement): AdWithReplacement? =
        if (isOn(first)) AdWithReplacement(first, replacement.takeIf(::isOn)) else null

    private fun isOn(placement: NativeAdPlacement): Boolean = repository.isAdOn(placement.configName)
}
