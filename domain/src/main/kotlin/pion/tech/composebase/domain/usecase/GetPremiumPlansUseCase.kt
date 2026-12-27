package pion.tech.composebase.domain.usecase

import pion.tech.composebase.domain.model.PremiumPlan
import pion.tech.composebase.domain.repository.PremiumRepository
import javax.inject.Inject

class GetPremiumPlansUseCase @Inject constructor(private val repository: PremiumRepository) {
    suspend operator fun invoke(): List<PremiumPlan> = repository.getPlans()
}
