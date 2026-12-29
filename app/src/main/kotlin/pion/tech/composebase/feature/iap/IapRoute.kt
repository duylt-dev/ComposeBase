package pion.tech.composebase.feature.iap

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import pion.tech.composebase.core.ads.showPreloadedInterstitial
import pion.tech.composebase.core.mvi.CollectEffects
import pion.tech.composebase.core.util.AppLinks
import pion.tech.composebase.core.util.tryOpenUri
import pion.tech.composebase.domain.model.AdPlacements

/**
 * Back leaves without an ad.
 *
 * @param isInOpeningFlow whether the close button may show an interstitial first.
 * @param isVisible false while a pager only prepares this page: Back then belongs to the page on the screen.
 */
@Composable
fun IapRoute(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    isInOpeningFlow: Boolean = false,
    isVisible: Boolean = true,
    viewModel: IapViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current
    val uriHandler = LocalUriHandler.current
    val activity = LocalActivity.current

    LaunchedEffect(viewModel, isInOpeningFlow) {
        if (isInOpeningFlow) viewModel.onIntent(IapIntent.OpeningFlowStarted)
    }

    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            IapEffect.ShowPurchaseUnavailable -> scope.launch {
                snackbarHostState.showSnackbar(resources.getString(R.string.iap_unavailable))
            }
            IapEffect.OpenTerms -> if (!uriHandler.tryOpenUri(AppLinks.TERMS)) {
                scope.launch { snackbarHostState.showSnackbar(resources.getString(R.string.error_no_browser)) }
            }
            IapEffect.ShowCloseAd ->
                showPreloadedInterstitial(activity, AdPlacements.IAP_CLOSE_CONFIG) {
                    viewModel.onIntent(IapIntent.CloseAdDone)
                }
            IapEffect.Close -> onClose()
        }
    }

    BackHandler(enabled = isVisible) { viewModel.onIntent(IapIntent.BackClicked) }

    IapScreen(
        state = state,
        onIntent = viewModel::onIntent,
        snackbarHostState = snackbarHostState,
        modifier = modifier,
    )
}
