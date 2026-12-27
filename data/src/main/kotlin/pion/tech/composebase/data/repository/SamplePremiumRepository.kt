package pion.tech.composebase.data.repository

import pion.tech.composebase.domain.model.PlanPeriod
import pion.tech.composebase.domain.model.PremiumPlan
import pion.tech.composebase.domain.repository.PremiumRepository
import javax.inject.Inject

/**
 * Sample plans for the paywall UI. Nothing here is sold.
 *
 * A real app writes another [PremiumRepository] on top of its billing SDK and binds it in `DataModule.kt`.
 */
internal class SamplePremiumRepository @Inject constructor() : PremiumRepository {

    override suspend fun getPlans(): List<PremiumPlan> = listOf(
        PremiumPlan(id = "weekly", period = PlanPeriod.WEEKLY, price = "$2.99", freeTrialDays = 3),
        PremiumPlan(id = "monthly", period = PlanPeriod.MONTHLY, price = "$7.99"),
        PremiumPlan(id = "yearly", period = PlanPeriod.YEARLY, price = "$39.99"),
        PremiumPlan(id = "lifetime", period = PlanPeriod.LIFETIME, price = "$59.99"),
    )
}
