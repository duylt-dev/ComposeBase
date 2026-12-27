package pion.tech.composebase.data.local

import androidx.room.withTransaction
import javax.inject.Inject

/** Runs several DAO writes as one. An interface, so repositories can be tested without a database. */
internal interface TransactionRunner {
    suspend fun run(block: suspend () -> Unit)
}

internal class RoomTransactionRunner @Inject constructor(
    private val database: AppDatabase,
) : TransactionRunner {
    override suspend fun run(block: suspend () -> Unit) = database.withTransaction { block() }
}
