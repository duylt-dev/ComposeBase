package pion.tech.composebase.core.ads

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.LayoutRes
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.doOnAttach
import androidx.core.view.isGone
import androidx.core.view.updateLayoutParams
import com.pion.libads.adhelper.destroyNativeAd
import com.pion.libads.adhelper.getNativeTemplateByConfigName
import com.pion.libads.adhelper.loadNativeAd
import com.pion.libads.adhelper.showNativeAd
import pion.tech.composebase.R
import pion.tech.composebase.domain.model.NativeAdPlacement
import com.pion.libads.R as LibAdsR

/**
 * Requests every space of [placement] from the network, for a screen that opens later. The library skips a space
 * that is already loading or loaded.
 */
fun preloadNativeAd(placement: NativeAdPlacement) {
    placement.spaceNames.forEach { loadNativeAd(configName = placement.configName, spaceName = it) }
}

/**
 * Shows [placement], and requests it from the network when it was not preloaded. A loading view fills the place
 * until the first ad arrives. When [placement] changes, the ad on the screen stays until the new one is ready.
 *
 * The template in the config sets the height, and the loading view already has it. A collapsible template loads at
 * its collapsed height, then expands and pushes its neighbours away instead of covering them. The ad is destroyed
 * when this leaves the composition.
 *
 * @param onCloseOrFail called when there is nothing to show: remove this from the screen.
 * @param canShow while false only the loading view is drawn: a pager prepares pages that nobody sees yet, and an
 * ad shown there would count as an impression.
 */
@Composable
fun NativeAd(
    placement: NativeAdPlacement,
    onClick: () -> Unit,
    onCloseOrFail: () -> Unit,
    modifier: Modifier = Modifier,
    canShow: Boolean = true,
) {
    AdSlot(placement = placement, onCloseOrFail = onCloseOrFail, modifier = modifier) { ad, onAdShow, onAdCloseOrFail ->
        NativeAdView(
            placement = ad,
            canShow = canShow,
            onShow = onAdShow,
            onClick = onClick,
            onCloseOrFail = onAdCloseOrFail,
        )
    }
}

/**
 * Draws one ad. It never changes to another placement: [AdSlot] draws a new one instead. An ad that was never
 * requested is not destroyed either, so a preloaded one survives a swipe that turns back halfway.
 *
 * Ghi chú: Phần ratio nên được yêu cầu để cung cấp thông tin về khung ratio cố định sau
 * (tránh lỗi height của Loading View và height của quảng cáo thật bị khác nhau quá lớn).
 * Hiện tại đang bị mã hóa bởi Proguard.
 */
@Composable
private fun NativeAdView(
    placement: NativeAdPlacement,
    canShow: Boolean,
    onShow: () -> Unit,
    onClick: () -> Unit,
    onCloseOrFail: () -> Unit,
) {
    var adContainer by remember { mutableStateOf<ViewGroup?>(null) }
    var isRequested by remember { mutableStateOf(false) }
    val currentOnShow by rememberUpdatedState(onShow)
    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnCloseOrFail by rememberUpdatedState(onCloseOrFail)
    AndroidView(
        factory = { context ->
            val root = LayoutInflater.from(context).inflate(R.layout.native_ad, FrameLayout(context), false)
            val container = root.nativeAdContainer()
            container.reserveTemplateHeight(getNativeTemplateByConfigName(placement.configName)?.b)
            adContainer = container
            root
        },
        modifier = Modifier.fillMaxWidth(),
        onRelease = {
            if (isRequested) {
                destroyNativeAd(listSpaceName = placement.spaceNames, viewGroupAds = it.nativeAdContainer())
            }
        },
    )
    LaunchOnceWhen(canShow && adContainer != null) {
        isRequested = true
        adContainer?.doOnAttach {
            showNativeAdIn(
                container = it as ViewGroup,
                placement = placement,
                onShow = { currentOnShow() },
                onClick = { currentOnClick() },
                onCloseOrFail = { currentOnCloseOrFail() },
            )
        }
    }
}

private fun View.nativeAdContainer(): ViewGroup = findViewById(R.id.native_ad_container)

/**
 * Gives this container the height that the library sets a moment later, so the loading view does not jump.
 * Without a [templateLayout], or with one that has no height of its own, the container keeps its height.
 */
internal fun ViewGroup.reserveTemplateHeight(@LayoutRes templateLayout: Int?) {
    if (templateLayout == null) return
    val template = LayoutInflater.from(context).inflate(templateLayout, FrameLayout(context), false)
    val content = template.findViewById<View>(LibAdsR.id.content_container) ?: return
    updateLayoutParams { height = content.layoutParams.height }
}

/** What a detached [container] reports belongs to an ad that has left the screen, so it is dropped. */
private fun showNativeAdIn(
    container: ViewGroup,
    placement: NativeAdPlacement,
    onShow: () -> Unit,
    onClick: () -> Unit,
    onCloseOrFail: () -> Unit,
) {
    val reportIfClosed = { if (container.isGone) onCloseOrFail() }
    showNativeAd(
        configName = placement.configName,
        listSpaceName = placement.spaceNames,
        viewGroupAds = container,
        onAdShow = { if (container.isAttachedToWindow) onShow() },
        onAdFailed = { _, _ -> if (container.isAttachedToWindow) onCloseOrFail() },
        onAdClicked = {
            reportIfClosed()
            onClick()
        },
        onClickCloseNativeCollapsible = reportIfClosed,
    )
}
