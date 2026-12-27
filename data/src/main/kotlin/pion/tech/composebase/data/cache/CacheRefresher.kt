package pion.tech.composebase.data.cache

import pion.tech.composebase.data.local.TransactionRunner
import pion.tech.composebase.data.local.dao.CacheMetadataDao
import pion.tech.composebase.data.local.entity.CacheMetadataEntity
import pion.tech.composebase.data.remote.apiCall
import java.time.Clock
import javax.inject.Inject
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * The one way API data enters the database. Repositories read from Room and call [refresh] to
 * fill it; they never return an API response directly, so Room stays the single source of truth.
 */
internal class CacheRefresher @Inject constructor(
    private val metadataDao: CacheMetadataDao,
    private val transaction: TransactionRunner,
    private val config: CacheConfig,
    private val clock: Clock,
) {
    /**
     * Calls the API when the data under [key] has expired, or always with [force].
     * Throws `AppException` on failure and leaves the stored data untouched.
     * Data and its timestamp are saved in one transaction: data must never be marked fresh without being saved.
     *
     * @param key unique per data set. Include the parameters of the request, e.g. `"posts/user/7"`.
     */
    suspend fun <T> refresh(
        key: String,
        force: Boolean,
        maxAge: Duration = config.defaultMaxAge,
        fetch: suspend () -> T,
        save: suspend (T) -> Unit,
    ) {
        if (!force && isFresh(key, maxAge)) return
        val response = apiCall(fetch)
        transaction.run {
            save(response)
            metadataDao.upsert(CacheMetadataEntity(key, clock.millis()))
        }
    }

    /** A negative age means the device clock was moved back: the data counts as expired. */
    private suspend fun isFresh(key: String, maxAge: Duration): Boolean {
        if (!config.isEnabled) return false
        val fetchedAt = metadataDao.fetchedAt(key) ?: return false
        val age = (clock.millis() - fetchedAt).milliseconds
        return !age.isNegative() && age < maxAge
    }
}
