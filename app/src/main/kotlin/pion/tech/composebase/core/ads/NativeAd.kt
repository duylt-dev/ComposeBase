package pion.tech.composebase.core.ads

import com.pion.libads.adhelper.loadNativeAd
import pion.tech.composebase.domain.model.NativeAdPlacement

/**
 * Requests every space of [placement] from the network, for a screen that opens later. The library skips a space
 * that is already loading or loaded.
 */
fun preloadNativeAd(placement: NativeAdPlacement) {
    placement.spaceNames.forEach { loadNativeAd(configName = placement.configName, spaceName = it) }
}
