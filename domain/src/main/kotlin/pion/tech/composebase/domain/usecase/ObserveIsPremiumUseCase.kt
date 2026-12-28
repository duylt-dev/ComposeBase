package pion.tech.composebase.domain.usecase

import kotlinx.coroutines.flow.Flow
import pion.tech.composebase.domain.repository.PremiumStatusRepository
import javax.inject.Inject

class ObserveIsPremiumUseCase @Inject constructor(private val repository: PremiumStatusRepository) {
    operator fun invoke(): Flow<Boolean> = repository.observeIsPremium()
}
