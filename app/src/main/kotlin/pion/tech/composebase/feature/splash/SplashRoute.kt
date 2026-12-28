package pion.tech.composebase.feature.splash

import android.app.Activity
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import com.pion.libads.adhelper.getDisplayConfig
import com.pion.libads.adhelper.isAdReadyToShow
import com.pion.libads.adhelper.loadNativeInterstitialAd
import com.pion.libads.adhelper.showInterstitialAd
import com.pion.libads.adhelper.showNativeInterstitialAd
import com.pion.libads.adhelper.showOpenAppAd
import pion.tech.composebase.core.ads.preloadNativeAd
import pion.tech.composebase.core.mvi.CollectEffects
import pion.tech.composebase.domain.model.AdPlacements
import pion.tech.composebase.domain.model.SplashAdFormat

@Composable
fun SplashRoute(
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SplashViewModel = hiltViewModel(),
) {
    val activity = LocalActivity.current

    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is SplashEffect.PreloadLanguageAds -> effect.placements.forEach(::preloadNativeAd)
            is SplashEffect.ShowAd -> showSplashAdByFormat(activity, effect.format, viewModel::onIntent)
            SplashEffect.NavigateNext -> onFinish()
        }
    }

    SplashScreen(modifier = modifier)
}

/**
 * Asks the ads library to load the ad of [format] and show it over [activity], then reports each step through
 * [onIntent]. `onAdDone` also follows a failure, so `onAdFailed` is not needed.
 *
 * A native ad that is ready opens under the interstitial, so closing that one uncovers it and not the splash. One that
 * is still loading waits for the view model, which asks for it when the interstitial is closed.
 */
private fun showSplashAdByFormat(
    activity: Activity?,
    format: SplashAdFormat,
    onIntent: (SplashIntent) -> Unit,
) {
    if (activity == null) {
        onIntent(SplashIntent.AdClosedOrFailed(format))
        return
    }
    onIntent(SplashIntent.AdLoadStarted(format))
    val timeout = SplashViewModel.AD_LOAD_TIMEOUT.inWholeMilliseconds
    val onAdShow = { onIntent(SplashIntent.AdOpened(format)) }
    val onAdDone = { _: Boolean, _: Int?, _: String? -> onIntent(SplashIntent.AdClosedOrFailed(format)) }
    when (format) {
        SplashAdFormat.APP_OPEN ->
            showOpenAppAd(
                configName = AdPlacements.SPLASH_CONFIG,
                spaceName = AdPlacements.SPLASH_APP_OPEN_SPACE,
                activity = activity,
                timeout = timeout,
                onAdShow = onAdShow,
                onAdDone = onAdDone,
            )

        SplashAdFormat.INTERSTITIAL -> {
            preloadNativeAfterInterstitial()
            showInterstitialAd(
                configName = AdPlacements.SPLASH_CONFIG,
                spaceName = AdPlacements.SPLASH_INTERSTITIAL_SPACE,
                activity = activity,
                timeout = timeout,
                isShowLoadingDialog = false,
                onAdShow = {
                    onAdShow()
                    if (isAdReadyToShow(AdPlacements.SPLASH_AFTER_INTER_NATIVE_SPACE)) {
                        showSplashAdByFormat(activity, SplashAdFormat.NATIVE_INTERSTITIAL, onIntent)
                    }
                },
                onAdDone = onAdDone,
            )
        }

        SplashAdFormat.NATIVE_INTERSTITIAL ->
            showNativeInterstitialAd(
                configName = AdPlacements.SPLASH_AFTER_INTER_CONFIG,
                spaceName = AdPlacements.SPLASH_AFTER_INTER_NATIVE_SPACE,
                activity = activity,
                timeout = SplashViewModel.NATIVE_LOAD_TIMEOUT.inWholeMilliseconds,
                isShowLoadingDialog = false,
                onAdShow = {
                    onAdShow()
                    (activity as? LifecycleOwner)?.lifecycle?.runOnDestroy {
                        onIntent(SplashIntent.AdClosedOrFailed(format))
                    }
                },
                onAdDone = onAdDone,
            )
    }
}

/**
 * The native ad is a dialog of the activity. When a rotation destroys the activity, the library removes the ad and
 * reports nothing, so without this the splash would never end.
 */
internal fun Lifecycle.runOnDestroy(action: () -> Unit) {
    addObserver(
        object : DefaultLifecycleObserver {
            override fun onDestroy(owner: LifecycleOwner) = action()
        },
    )
}

/** Loads while the interstitial is open, so the native ad follows without a wait. Loads nothing when it is off. */
private fun preloadNativeAfterInterstitial() {
    if (getDisplayConfig(AdPlacements.SPLASH_AFTER_INTER_CONFIG)?.isOn != true) return
    loadNativeInterstitialAd(
        configName = AdPlacements.SPLASH_AFTER_INTER_CONFIG,
        spaceName = AdPlacements.SPLASH_AFTER_INTER_NATIVE_SPACE,
    )
}

/**
 * Sample, not used by the app: one library call runs a fixed order and ignores the type of the config.
 * Interstitial with a native ad, else app open, else the native ad alone. The native ad is the last of the order,
 * so its end leaves the splash. For now nothing is shown.
 *
 * TODO Cần xử lý trước khi dùng lời gọi bên dưới
 * 1. Nhờ module Ads cho phép destinationToShowAds = null. Hiện tham số này là Int bắt buộc và thư viện tìm
 *    màn hiện tại qua NavHostFragment. Compose không có nên quảng cáo luôn lỗi "show wrong destination".
 * 2. Gọi initPreloadInterstitial() khi thư viện sẵn sàng, vì hàm này lấy interstitial từ kho tải sẵn.
 * 3. Tăng SplashViewModel.AD_CALLBACK_TIMEOUT: hàm này có thể chờ thêm 7 giây trước khi tính timeout.
 * 4. Thêm tham số activity, bỏ dòng báo AdClosedOrFailed ở thân hàm.
 *
 * ```
 * onIntent(SplashIntent.AdLoadStarted(SplashAdFormat.INTERSTITIAL))
 * showSplashAdNew(
 *     configName = AdPlacements.SPLASH_CONFIG,
 *     openAppSpaceName = AdPlacements.SPLASH_APP_OPEN_SPACE,
 *     nativeAfterInterConfigName = AdPlacements.SPLASH_AFTER_INTER_CONFIG,
 *     nativeAfterInterSpaceName = AdPlacements.SPLASH_AFTER_INTER_NATIVE_SPACE,
 *     timeout = SplashViewModel.AD_LOAD_TIMEOUT.inWholeMilliseconds,
 *     activity = activity,
 *     destinationToShowAds = null,
 *     onAdShow = { onIntent(SplashIntent.AdOpened(SplashAdFormat.INTERSTITIAL)) },
 *     onAdDone = { _, _, _ -> onIntent(SplashIntent.AdClosedOrFailed(SplashAdFormat.NATIVE_INTERSTITIAL)) },
 * )
 * ```
 */
internal fun showSplashAdInFixedOrder(onIntent: (SplashIntent) -> Unit) {
    onIntent(SplashIntent.AdClosedOrFailed(SplashAdFormat.NATIVE_INTERSTITIAL))
}
