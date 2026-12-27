package pion.tech.composebase.feature.iap

import pion.tech.composebase.core.mvi.UiEffect
import pion.tech.composebase.core.mvi.UiIntent
import pion.tech.composebase.core.mvi.UiState
import pion.tech.composebase.domain.model.PremiumPlan

data class IapState(
    val plans: List<PremiumPlan> = emptyList(),
    val selectedPlanId: String? = null,
) : UiState {
    val selectedPlan: PremiumPlan? get() = plans.find { it.id == selectedPlanId }
}

sealed interface IapIntent : UiIntent {
    data class PlanClicked(val planId: String) : IapIntent
    data object PurchaseClicked : IapIntent
    data object RestoreClicked : IapIntent
    data object TermsClicked : IapIntent
    data object CloseClicked : IapIntent
}

sealed interface IapEffect : UiEffect {
    /** The base has no billing SDK: buying and restoring only explain that. */
    data object ShowPurchaseUnavailable : IapEffect
    data object OpenTerms : IapEffect
    data object Close : IapEffect
}
