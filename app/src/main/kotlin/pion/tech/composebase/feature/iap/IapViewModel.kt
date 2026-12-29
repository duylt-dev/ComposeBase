package pion.tech.composebase.feature.iap

import dagger.hilt.android.lifecycle.HiltViewModel
import pion.tech.composebase.core.mvi.MviViewModel
import pion.tech.composebase.domain.usecase.AwaitOnboardingAdsUseCase
import pion.tech.composebase.domain.usecase.GetPremiumPlansUseCase
import javax.inject.Inject

@HiltViewModel
class IapViewModel @Inject constructor(
    getPremiumPlans: GetPremiumPlansUseCase,
    private val awaitOnboardingAds: AwaitOnboardingAdsUseCase,
) : MviViewModel<IapState, IapIntent, IapEffect>(IapState()) {

    /** Stays false from Settings, and until the user has allowed ads: closing never waits for that. */
    private var hasCloseAd = false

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
            IapIntent.OpeningFlowStarted -> launchSafely { hasCloseAd = awaitOnboardingAds().hasIapCloseAd }
            IapIntent.CloseClicked -> sendEffect(if (hasCloseAd) IapEffect.ShowCloseAd else IapEffect.Close)
            IapIntent.CloseAdDone,
            IapIntent.ContinueFreeClicked,
            IapIntent.BackClicked,
            -> sendEffect(IapEffect.Close)
        }
    }
}
