package pion.tech.composebase.domain.usecase

import pion.tech.composebase.domain.model.AdWithReplacement
import pion.tech.composebase.domain.model.NativeAdPlacement
import pion.tech.composebase.domain.repository.AdsRepository

/** Null when [first] is off: that turns the whole place off, even when [replacement] is on. */
internal fun AdsRepository.adWithReplacement(
    first: NativeAdPlacement,
    replacement: NativeAdPlacement? = null,
): AdWithReplacement? =
    if (isAdOn(first.configName)) {
        AdWithReplacement(first, replacement?.takeIf { isAdOn(it.configName) })
    } else {
        null
    }
