package pion.tech.composebase.feature.iap

import androidx.activity.compose.BackHandler
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalUriHandler
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import pion.tech.composebase.R
import pion.tech.composebase.core.mvi.CollectEffects
import pion.tech.composebase.core.util.AppLinks
import pion.tech.composebase.core.util.tryOpenUri

/** Back does the same as the close button: in the first-open flow it continues to Home. */
@Composable
fun IapRoute(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: IapViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current
    val uriHandler = LocalUriHandler.current

    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            IapEffect.ShowPurchaseUnavailable -> scope.launch {
                snackbarHostState.showSnackbar(resources.getString(R.string.iap_unavailable))
            }
            IapEffect.OpenTerms -> if (!uriHandler.tryOpenUri(AppLinks.TERMS)) {
                scope.launch { snackbarHostState.showSnackbar(resources.getString(R.string.error_no_browser)) }
            }
            IapEffect.Close -> onClose()
        }
    }

    BackHandler { viewModel.onIntent(IapIntent.CloseClicked) }

    IapScreen(
        state = state,
        onIntent = viewModel::onIntent,
        snackbarHostState = snackbarHostState,
        modifier = modifier,
    )
}
