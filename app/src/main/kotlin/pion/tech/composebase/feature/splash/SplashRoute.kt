package pion.tech.composebase.feature.splash

import android.app.Activity
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.pion.libads.adhelper.showInterstitialAd
import com.pion.libads.adhelper.showOpenAppAd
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
            is SplashEffect.ShowAd -> showSplashAd(activity, effect.format, viewModel::onIntent)
            SplashEffect.NavigateNext -> onFinish()
        }
    }

    SplashScreen(modifier = modifier)
}

/**
 * Loads the ad and shows it over [activity], reporting each step through [onIntent].
 * `onAdDone` also follows a failure, so `onAdFailed` is not needed.
 */
private fun showSplashAd(activity: Activity?, format: SplashAdFormat, onIntent: (SplashIntent) -> Unit) {
    if (activity == null) {
        onIntent(SplashIntent.AdFinished)
        return
    }
    onIntent(SplashIntent.AdRequested)
    val timeout = SplashViewModel.AD_LOAD_TIMEOUT.inWholeMilliseconds
    val onAdShow = { onIntent(SplashIntent.AdShown) }
    val onAdDone = { _: Boolean, _: Int?, _: String? -> onIntent(SplashIntent.AdFinished) }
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

        SplashAdFormat.INTERSTITIAL ->
            showInterstitialAd(
                configName = AdPlacements.SPLASH_CONFIG,
                spaceName = AdPlacements.SPLASH_INTERSTITIAL_SPACE,
                activity = activity,
                timeout = timeout,
                isShowLoadingDialog = false,
                onAdShow = onAdShow,
                onAdDone = onAdDone,
            )
    }
}
