package pion.tech.composebase.feature.settings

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
import pion.tech.composebase.core.util.toMessage
import pion.tech.composebase.core.util.tryOpenUri

@Composable
fun SettingsRoute(
    onNavigateBack: () -> Unit,
    onNavigateToPremium: () -> Unit,
    onNavigateToLanguage: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current
    val uriHandler = LocalUriHandler.current

    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            SettingsEffect.NavigateBack -> onNavigateBack()
            SettingsEffect.NavigateToPremium -> onNavigateToPremium()
            SettingsEffect.NavigateToLanguage -> onNavigateToLanguage()
            SettingsEffect.OpenPrivacyPolicy -> if (!uriHandler.tryOpenUri(AppLinks.PRIVACY_POLICY)) {
                scope.launch { snackbarHostState.showSnackbar(resources.getString(R.string.error_no_browser)) }
            }
            is SettingsEffect.ShowError -> scope.launch {
                snackbarHostState.showSnackbar(effect.error.toMessage(resources))
            }
        }
    }

    SettingsScreen(
        state = state,
        onIntent = viewModel::onIntent,
        snackbarHostState = snackbarHostState,
        modifier = modifier,
    )
}
