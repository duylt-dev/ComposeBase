package pion.tech.composebase.domain.repository

import pion.tech.composebase.domain.model.PremiumPlan

interface PremiumRepository {
    suspend fun getPlans(): List<PremiumPlan>
}
