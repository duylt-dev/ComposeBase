package pion.tech.composebase.feature.posts

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import pion.tech.composebase.core.mvi.CollectEffects
import pion.tech.composebase.core.util.toMessage

/** Snackbars get their own coroutine: showSnackbar suspends and would hold back the next effect. */
@Composable
fun PostsRoute(
    onNavigateToDetail: (Int) -> Unit,
    onNavigateToSettings: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PostsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current

    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is PostsEffect.NavigateToDetail -> onNavigateToDetail(effect.postId)
            PostsEffect.NavigateToSettings -> onNavigateToSettings()
            is PostsEffect.ShowError -> scope.launch {
                snackbarHostState.showSnackbar(effect.error.toMessage(resources))
            }
        }
    }

    PostsScreen(
        state = state,
        onIntent = viewModel::onIntent,
        snackbarHostState = snackbarHostState,
        modifier = modifier,
    )
}
