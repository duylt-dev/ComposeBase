package pion.tech.composebase.feature.language

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pion.tech.composebase.core.ads.preloadNativeAd
import pion.tech.composebase.core.mvi.CollectEffects

/** Without [onNavigateBack], as in the first-open flow, there is no back button. */
@Composable
fun LanguageRoute(
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
    onNavigateBack: (() -> Unit)? = null,
    viewModel: LanguageViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        if (onNavigateBack == null) viewModel.onIntent(LanguageIntent.OpeningFlowStarted)
    }

    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is LanguageEffect.PreloadAd -> preloadNativeAd(effect.placement)
            LanguageEffect.NavigateNext -> onFinish()
            LanguageEffect.NavigateBack -> onNavigateBack?.invoke()
        }
    }

    LanguageScreen(
        state = state,
        canGoBack = onNavigateBack != null,
        onIntent = viewModel::onIntent,
        modifier = modifier,
    )
}
