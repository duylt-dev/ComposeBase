package pion.tech.composebase.core.ads

import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.FrameLayout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.doOnAttach
import androidx.core.view.isGone
import com.pion.libads.adhelper.destroyNativeAd
import com.pion.libads.adhelper.loadNativeAd
import com.pion.libads.adhelper.showNativeAd
import pion.tech.composebase.domain.model.NativeAdPlacement

/**
 * Requests every space of [placement] from the network, for a screen that opens later. The library skips a space
 * that is already loading or loaded.
 */
fun preloadNativeAd(placement: NativeAdPlacement) {
    placement.spaceNames.forEach { loadNativeAd(configName = placement.configName, spaceName = it) }
}

/**
 * Shows [placement], and requests it from the network when it was not preloaded. The library sets the height
 * from the template in the config. The ad is destroyed when this leaves the composition.
 *
 * @param onCloseOrFail called when there is nothing to show: remove this from the screen.
 */
@Composable
fun NativeAd(
    placement: NativeAdPlacement,
    onClick: () -> Unit,
    onCloseOrFail: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnCloseOrFail by rememberUpdatedState(onCloseOrFail)
    key(placement) {
        AndroidView(
            factory = { context ->
                FrameLayout(context).apply {
                    layoutParams = ViewGroup.LayoutParams(MATCH_PARENT, WRAP_CONTENT)
                    doOnAttach {
                        showNativeAdIn(
                            container = this,
                            placement = placement,
                            onClick = { currentOnClick() },
                            onCloseOrFail = { currentOnCloseOrFail() },
                        )
                    }
                }
            },
            modifier = modifier.fillMaxWidth(),
            onRelease = { destroyNativeAd(listSpaceName = placement.spaceNames, viewGroupAds = it) },
        )
    }
}

/** A failure reported by a detached [container] belongs to a screen that is gone, so it is dropped. */
private fun showNativeAdIn(
    container: ViewGroup,
    placement: NativeAdPlacement,
    onClick: () -> Unit,
    onCloseOrFail: () -> Unit,
) {
    val reportIfClosed = { if (container.isGone) onCloseOrFail() }
    showNativeAd(
        configName = placement.configName,
        listSpaceName = placement.spaceNames,
        viewGroupAds = container,
        onAdFailed = { _, _ -> if (container.isAttachedToWindow) onCloseOrFail() },
        onAdClicked = {
            reportIfClosed()
            onClick()
        },
        onClickCloseNativeCollapsible = reportIfClosed,
    )
}
