package pion.tech.composebase.feature.iap

import app.cash.turbine.test
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import pion.tech.composebase.domain.model.PlanPeriod
import pion.tech.composebase.domain.model.PremiumPlan
import pion.tech.composebase.domain.repository.PremiumRepository
import pion.tech.composebase.domain.usecase.GetPremiumPlansUseCase
import pion.tech.composebase.testing.MainDispatcherRule

class IapViewModelTest {

    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val weekly = PremiumPlan("weekly", PlanPeriod.WEEKLY, "$1")
    private val yearly = PremiumPlan("yearly", PlanPeriod.YEARLY, "$9")

    private fun viewModel(vararg plans: PremiumPlan): IapViewModel {
        val repository = object : PremiumRepository {
            override suspend fun getPlans() = plans.toList()
        }
        return IapViewModel(GetPremiumPlansUseCase(repository))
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
}
