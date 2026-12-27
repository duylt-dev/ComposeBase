package pion.tech.composebase.feature.iap

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import pion.tech.composebase.R
import pion.tech.composebase.core.designsystem.component.SelectableRow
import pion.tech.composebase.core.designsystem.theme.Spacing
import pion.tech.composebase.domain.model.PlanPeriod
import pion.tech.composebase.domain.model.PremiumPlan

private val Benefits = listOf(
    R.string.iap_benefit_no_ads,
    R.string.iap_benefit_all_features,
    R.string.iap_benefit_support,
)

@Composable
internal fun IapBenefits(modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        Benefits.forEach { benefit ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
                Icon(
                    painter = painterResource(R.drawable.ic_check),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(text = stringResource(benefit), style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

/** A handful of rows: a Column is enough, a lazy list would only add cost. */
@Composable
internal fun IapPlans(state: IapState, onPlanClick: (String) -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(Spacing.small),
    ) {
        state.plans.forEach { plan ->
            key(plan.id) {
                PlanCard(
                    plan = plan,
                    selected = plan.id == state.selectedPlanId,
                    onClick = { onPlanClick(plan.id) },
                )
            }
        }
    }
}

@Composable
private fun PlanCard(
    plan: PremiumPlan,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val container = with(MaterialTheme.colorScheme) { if (selected) primaryContainer else surface }
    OutlinedCard(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.outlinedCardColors(containerColor = container),
    ) {
        SelectableRow(selected = selected, onClick = onClick) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(plan.period.labelRes),
                    style = MaterialTheme.typography.titleMedium,
                )
                if (plan.freeTrialDays > 0) {
                    Text(
                        text = stringResource(R.string.iap_free_trial, plan.freeTrialDays),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            Text(text = plan.price, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@get:StringRes
private val PlanPeriod.labelRes: Int
    get() = when (this) {
        PlanPeriod.WEEKLY -> R.string.iap_weekly
        PlanPeriod.MONTHLY -> R.string.iap_monthly
        PlanPeriod.YEARLY -> R.string.iap_yearly
        PlanPeriod.LIFETIME -> R.string.iap_lifetime
    }
