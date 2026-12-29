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
    /** The paywall is the last page of onboarding, not a page of Settings. May be sent again after a restart. */
    data object OpeningFlowStarted : IapIntent

    data class PlanClicked(val planId: String) : IapIntent
    data object PurchaseClicked : IapIntent
    data object RestoreClicked : IapIntent
    data object TermsClicked : IapIntent

    data object ContinueFreeClicked : IapIntent

    data object BackClicked : IapIntent

    data object CloseClicked : IapIntent

    /** The ad after [CloseClicked] is closed, or there was none. May be sent more than once. */
    data object CloseAdDone : IapIntent
}

sealed interface IapEffect : UiEffect {
    /** The base has no billing SDK: buying and restoring only explain that. */
    data object ShowPurchaseUnavailable : IapEffect
    data object OpenTerms : IapEffect

    /** Shows an interstitial, then reports [IapIntent.CloseAdDone]. */
    data object ShowCloseAd : IapEffect

    data object Close : IapEffect
}
