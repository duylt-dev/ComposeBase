package pion.tech.composebase.feature.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import pion.tech.composebase.core.mvi.CollectEffects

/**
 * Back goes to the previous page, and leaves the app from the first one.
 *
 * The page is read through snapshotFlow: read directly, it would redraw the screen during every swipe.
 */
@Composable
fun OnboardingRoute(
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val pagerState = rememberPagerState { state.pages.size }
    val scope = rememberCoroutineScope()

    LaunchedEffect(pagerState, viewModel) {
        snapshotFlow { pagerState.currentPage }
            .collect { viewModel.onIntent(OnboardingIntent.PageShown(it)) }
    }

    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is OnboardingEffect.ScrollToPage -> scope.launch { pagerState.animateScrollToPage(effect.page) }
            OnboardingEffect.NavigateNext -> onFinish()
        }
    }

    BackHandler(enabled = state.currentPage > 0) { viewModel.onIntent(OnboardingIntent.BackClicked) }

    OnboardingScreen(
        state = state,
        pagerState = pagerState,
        onIntent = viewModel::onIntent,
        modifier = modifier,
    )
}
