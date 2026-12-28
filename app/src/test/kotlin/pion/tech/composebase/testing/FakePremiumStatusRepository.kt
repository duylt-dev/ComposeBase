package pion.tech.composebase.testing

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import pion.tech.composebase.domain.repository.PremiumStatusRepository

class FakePremiumStatusRepository(isPremium: Boolean = false) : PremiumStatusRepository {
    private val isPremium = MutableStateFlow(isPremium)

    override fun observeIsPremium(): Flow<Boolean> = isPremium
}
