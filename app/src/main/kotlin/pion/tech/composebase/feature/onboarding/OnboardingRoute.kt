package pion.tech.composebase.feature.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import pion.tech.composebase.core.ads.preloadIapCloseAd
import pion.tech.composebase.core.ads.preloadNativeAd
import pion.tech.composebase.core.mvi.CollectEffects

/**
 * Back goes to the previous page, and leaves the app from the first one.
 *
 * The page is read through snapshotFlow: read directly, it would redraw the screen during every swipe.
 *
 * @param premiumPage the paywall, on the last page. It handles Back and leaves onboarding by itself. Its
 * `isVisible` is false while the pager only prepares it.
 */
@Composable
fun OnboardingRoute(
    premiumPage: @Composable (isVisible: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentPages by rememberUpdatedState(state.pages)
    val pagerState = rememberPagerState { state.pages.size }
    val scope = rememberCoroutineScope()

    LaunchedEffect(pagerState, viewModel) {
        snapshotFlow { currentPages.getOrNull(pagerState.currentPage) }
            .filterNotNull()
            .collect { viewModel.onIntent(OnboardingIntent.PageShown(it)) }
    }

    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is OnboardingEffect.ScrollToPage -> {
                val index = currentPages.indexOf(effect.page)
                if (index >= 0) scope.launch { pagerState.animateScrollToPage(index) }
            }
            is OnboardingEffect.PreloadAd -> preloadNativeAd(effect.placement)
            OnboardingEffect.PreloadIapCloseAd -> preloadIapCloseAd()
        }
    }

    BackHandler(enabled = state.canGoBack) { viewModel.onIntent(OnboardingIntent.BackClicked) }

    OnboardingScreen(
        state = state,
        pagerState = pagerState,
        onIntent = viewModel::onIntent,
        premiumPage = premiumPage,
        modifier = modifier,
    )
}
