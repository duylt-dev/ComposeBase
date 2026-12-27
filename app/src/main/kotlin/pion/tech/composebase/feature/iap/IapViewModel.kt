package pion.tech.composebase.feature.iap

import dagger.hilt.android.lifecycle.HiltViewModel
import pion.tech.composebase.core.mvi.MviViewModel
import pion.tech.composebase.domain.usecase.GetPremiumPlansUseCase
import javax.inject.Inject

@HiltViewModel
class IapViewModel @Inject constructor(
    getPremiumPlans: GetPremiumPlansUseCase,
) : MviViewModel<IapState, IapIntent, IapEffect>(IapState()) {

    init {
        launchSafely {
            val plans = getPremiumPlans()
            setState { copy(plans = plans, selectedPlanId = plans.firstOrNull()?.id) }
        }
    }

    override fun onIntent(intent: IapIntent) {
        when (intent) {
            is IapIntent.PlanClicked -> setState { copy(selectedPlanId = intent.planId) }
            IapIntent.PurchaseClicked,
            IapIntent.RestoreClicked,
            -> sendEffect(IapEffect.ShowPurchaseUnavailable)
            IapIntent.TermsClicked -> sendEffect(IapEffect.OpenTerms)
            IapIntent.CloseClicked -> sendEffect(IapEffect.Close)
        }
    }
}
