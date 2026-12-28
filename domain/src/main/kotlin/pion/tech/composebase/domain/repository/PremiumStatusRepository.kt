package pion.tech.composebase.domain.repository

import kotlinx.coroutines.flow.Flow

/** Tells the whole app whether the user is Premium. Read it here, not from the ads library. */
interface PremiumStatusRepository {
    /** Starts with the value saved by the last run, then follows every change. */
    fun observeIsPremium(): Flow<Boolean>
}
