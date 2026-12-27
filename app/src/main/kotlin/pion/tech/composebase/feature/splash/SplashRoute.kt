package pion.tech.composebase.feature.splash

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import pion.tech.composebase.core.mvi.CollectEffects

@Composable
fun SplashRoute(
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SplashViewModel = hiltViewModel(),
) {
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            SplashEffect.NavigateNext -> onFinish()
        }
    }

    SplashScreen(modifier = modifier)
}
