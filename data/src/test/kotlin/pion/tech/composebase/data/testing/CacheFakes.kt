package pion.tech.composebase.data.testing

import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.time.Duration
import pion.tech.composebase.data.local.TransactionRunner
import pion.tech.composebase.data.local.dao.CacheMetadataDao
import pion.tech.composebase.data.local.entity.CacheMetadataEntity

internal class InMemoryCacheMetadataDao : CacheMetadataDao {
    private val rows = mutableMapOf<String, Long>()

    override suspend fun fetchedAt(key: String): Long? = rows[key]
    override suspend fun upsert(metadata: CacheMetadataEntity) {
        rows[metadata.key] = metadata.fetchedAtMillis
    }
}

internal object DirectTransactionRunner : TransactionRunner {
    override suspend fun run(block: suspend () -> Unit) = block()
}

internal class MutableClock(private var now: Long = 1_800_000_000_000) : Clock() {
    fun advanceBy(duration: Duration) {
        now += duration.inWholeMilliseconds
    }

    override fun instant(): Instant = Instant.ofEpochMilli(now)
    override fun getZone(): ZoneId = ZoneOffset.UTC
    override fun withZone(zone: ZoneId): Clock = this
}
