package pion.tech.composebase.core.ads

import android.app.Activity
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import com.pion.libads.adhelper.initNativeAfterInter
import com.pion.libads.adhelper.initPreloadInterstitial
import com.pion.libads.adhelper.showInterstitialAd
import pion.tech.composebase.domain.model.AdPlacements

/**
 * Requests, from the network, the interstitial for closing the paywall and the native ad that follows it.
 * Call once, and only when ads are allowed.
 */
fun preloadIapCloseAd() {
    initPreloadInterstitial(
        mainSpaceName = AdPlacements.PRELOADED_INTERSTITIAL_SPACE_1,
        secondSpaceName = AdPlacements.PRELOADED_INTERSTITIAL_SPACE_2,
    )
    initNativeAfterInter(
        configNameNativeAfterInter = AdPlacements.AFTER_INTERSTITIAL.configName,
        listSpaceNameNativeAfterInter = AdPlacements.AFTER_INTERSTITIAL.spaceNames,
    )
}

/**
 * Shows a preloaded interstitial over [activity], then its native ad when the config [configName] asks for one.
 *
 * @param onDone called when the ads are closed, when there is none to show, and when [activity] is destroyed:
 * then the library reports nothing. May be called more than once.
 */
fun showPreloadedInterstitial(activity: Activity?, configName: String, onDone: () -> Unit) {
    if (activity == null) return onDone()
    (activity as? LifecycleOwner)?.lifecycle?.runOnDestroy(onDone)
    showInterstitialAd(configName = configName, activity = activity, onAdDone = { _, _, _ -> onDone() })
}

/**
 * A native ad after an interstitial is a dialog of the activity. When a restart destroys the activity, the library
 * removes the ad and reports nothing, so without this the screen that waits for the ad would never go on.
 */
internal fun Lifecycle.runOnDestroy(action: () -> Unit) {
    addObserver(
        object : DefaultLifecycleObserver {
            override fun onDestroy(owner: LifecycleOwner) = action()
        },
    )
}
