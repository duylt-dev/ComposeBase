package pion.tech.composebase.feature.iap

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import pion.tech.composebase.R
import pion.tech.composebase.core.designsystem.component.AppButton
import pion.tech.composebase.core.designsystem.component.AppIconButton
import pion.tech.composebase.core.designsystem.component.AppTopBar
import pion.tech.composebase.core.designsystem.component.rememberSingleClick
import pion.tech.composebase.core.designsystem.theme.AppTheme
import pion.tech.composebase.core.designsystem.theme.Spacing
import pion.tech.composebase.domain.model.PlanPeriod
import pion.tech.composebase.domain.model.PremiumPlan

@Composable
internal fun IapScreen(
    state: IapState,
    onIntent: (IapIntent) -> Unit,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            AppTopBar(
                title = stringResource(R.string.iap_title),
                actions = {
                    AppIconButton(onClick = { onIntent(IapIntent.CloseClicked) }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_close),
                            contentDescription = stringResource(R.string.common_close),
                        )
                    }
                },
            )
        },
        bottomBar = { IapBottomBar(canBuy = state.selectedPlan != null, onIntent = onIntent) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(Spacing.medium),
            verticalArrangement = Arrangement.spacedBy(Spacing.large),
        ) {
            Text(
                text = stringResource(R.string.iap_subtitle),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
            IapBenefits()
            IapPlans(state = state, onPlanClick = { onIntent(IapIntent.PlanClicked(it)) })
        }
    }
}

@Composable
private fun IapBottomBar(
    canBuy: Boolean,
    onIntent: (IapIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .navigationBarsPadding()
            .padding(horizontal = Spacing.medium),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AppButton(
            onClick = { onIntent(IapIntent.PurchaseClicked) },
            enabled = canBuy,
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(R.string.common_continue)) }
        LinkButton(text = stringResource(R.string.iap_continue_free), onClick = { onIntent(IapIntent.CloseClicked) })
        Text(
            text = stringResource(R.string.iap_renew_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Row {
            LinkButton(text = stringResource(R.string.iap_restore), onClick = { onIntent(IapIntent.RestoreClicked) })
            LinkButton(text = stringResource(R.string.iap_terms), onClick = { onIntent(IapIntent.TermsClicked) })
        }
    }
}

@Composable
private fun LinkButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    TextButton(onClick = rememberSingleClick(onClick), modifier = modifier) { Text(text) }
}

@PreviewLightDark
@Composable
private fun IapScreenPreview() = AppTheme {
    IapScreen(
        state = IapState(
            plans = listOf(
                PremiumPlan("weekly", PlanPeriod.WEEKLY, "$2.99", freeTrialDays = 3),
                PremiumPlan("yearly", PlanPeriod.YEARLY, "$39.99"),
            ),
            selectedPlanId = "weekly",
        ),
        onIntent = {},
        snackbarHostState = remember { SnackbarHostState() },
    )
}
