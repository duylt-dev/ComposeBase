package pion.tech.composebase.feature.postdetail

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import pion.tech.composebase.core.mvi.CollectEffects

@Composable
fun PostDetailRoute(
    postId: Int,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PostDetailViewModel = koinViewModel { parametersOf(postId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            PostDetailEffect.NavigateBack -> onNavigateBack()
        }
    }

    PostDetailScreen(state = state, onIntent = viewModel::onIntent, modifier = modifier)
}
