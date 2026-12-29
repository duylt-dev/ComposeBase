package pion.tech.composebase.feature.iap

import app.cash.turbine.test
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import pion.tech.composebase.domain.model.PlanPeriod
import pion.tech.composebase.domain.model.PremiumPlan
import pion.tech.composebase.domain.repository.PremiumRepository
import pion.tech.composebase.domain.usecase.AwaitOnboardingAdsUseCase
import pion.tech.composebase.domain.usecase.GetPremiumPlansUseCase
import pion.tech.composebase.domain.usecase.ObserveIsPremiumUseCase
import pion.tech.composebase.testing.FakeAdsRepository
import pion.tech.composebase.testing.FakeAdsRepository.Companion.ONBOARDING_CONFIGS
import pion.tech.composebase.testing.FakePremiumStatusRepository
import pion.tech.composebase.testing.MainDispatcherRule

class IapViewModelTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val weekly = PremiumPlan("weekly", PlanPeriod.WEEKLY, "$1")
    private val yearly = PremiumPlan("yearly", PlanPeriod.YEARLY, "$9")

    private fun viewModel(
        vararg plans: PremiumPlan,
        ads: FakeAdsRepository = FakeAdsRepository(ONBOARDING_CONFIGS),
    ): IapViewModel {
        val repository = object : PremiumRepository {
            override suspend fun getPlans() = plans.toList()
        }
        val observeIsPremium = ObserveIsPremiumUseCase(FakePremiumStatusRepository())
        return IapViewModel(GetPremiumPlansUseCase(repository), AwaitOnboardingAdsUseCase(ads, observeIsPremium))
    }

    private suspend fun IapViewModel.effectOf(intent: IapIntent): IapEffect {
        onIntent(intent)
        return effects.first()
    }

    @Test
    fun `the first plan is picked until the user picks another`() {
        val viewModel = viewModel(weekly, yearly)
        assertEquals(weekly, viewModel.state.value.selectedPlan)

        viewModel.onIntent(IapIntent.PlanClicked("yearly"))
        assertEquals(yearly, viewModel.state.value.selectedPlan)
    }

    @Test
    fun `without plans nothing can be bought`() {
        assertNull(viewModel().state.value.selectedPlan)
    }

    @Test
    fun `buying explains that purchases are not available`() = runTest {
        val viewModel = viewModel(weekly)
        viewModel.effects.test {
            viewModel.onIntent(IapIntent.PurchaseClicked)
            assertEquals(IapEffect.ShowPurchaseUnavailable, awaitItem())
        }
    }

    @Test
    fun `in the opening flow only the close button shows an ad`() = runTest {
        val viewModel = viewModel().apply { onIntent(IapIntent.OpeningFlowStarted) }
        assertEquals(IapEffect.ShowCloseAd, viewModel.effectOf(IapIntent.CloseClicked))
        assertEquals(IapEffect.Close, viewModel.effectOf(IapIntent.CloseAdDone))
        assertEquals(IapEffect.Close, viewModel.effectOf(IapIntent.ContinueFreeClicked))
        assertEquals(IapEffect.Close, viewModel.effectOf(IapIntent.BackClicked))
    }

    @Test
    fun `the close button shows no ad from Settings`() = runTest {
        assertEquals(IapEffect.Close, viewModel().effectOf(IapIntent.CloseClicked))
    }

    @Test
    fun `the close button never waits for consent, and shows no ad that is off`() = runTest {
        val waiting = FakeAdsRepository(ONBOARDING_CONFIGS).apply { adsAllowed = CompletableDeferred() }
        listOf(waiting, FakeAdsRepository()).forEach { ads ->
            val viewModel = viewModel(ads = ads).apply { onIntent(IapIntent.OpeningFlowStarted) }
            assertEquals(IapEffect.Close, viewModel.effectOf(IapIntent.CloseClicked))
        }
    }
}
