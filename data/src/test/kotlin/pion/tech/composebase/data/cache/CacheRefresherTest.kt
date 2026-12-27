package pion.tech.composebase.data.cache

import java.io.IOException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import pion.tech.composebase.data.testing.DirectTransactionRunner
import pion.tech.composebase.data.testing.InMemoryCacheMetadataDao
import pion.tech.composebase.data.testing.MutableClock
import pion.tech.composebase.domain.model.AppException

class CacheRefresherTest {

    private val clock = MutableClock()
    private var fetchCount = 0

    private fun refresher(isEnabled: Boolean = true) = CacheRefresher(
        metadataDao = InMemoryCacheMetadataDao(),
        transaction = DirectTransactionRunner,
        config = CacheConfig(isEnabled = isEnabled, defaultMaxAge = 30.minutes),
        clock = clock,
    )

    private suspend fun CacheRefresher.load(
        key: String = "key",
        force: Boolean = false,
        maxAge: Duration = 30.minutes,
        save: suspend (Int) -> Unit = {},
    ) = refresh(key = key, force = force, maxAge = maxAge, fetch = { ++fetchCount }, save = save)

    @Test
    fun `data is fetched again only once it has expired`() = runTest {
        val refresher = refresher()
        refresher.load()

        clock.advanceBy(30.minutes - 1.milliseconds)
        refresher.load()
        assertEquals(1, fetchCount)

        clock.advanceBy(1.milliseconds)
        refresher.load()
        assertEquals(2, fetchCount)
    }

    @Test
    fun `force ignores the cache`() = runTest {
        val refresher = refresher()
        refresher.load()
        refresher.load(force = true)

        assertEquals(2, fetchCount)
    }

    @Test
    fun `a disabled cache always fetches`() = runTest {
        val refresher = refresher(isEnabled = false)
        refresher.load()
        refresher.load()

        assertEquals(2, fetchCount)
    }

    @Test
    fun `a repository can shorten the age, and keys expire separately`() = runTest {
        val refresher = refresher()
        refresher.load(key = "a")
        refresher.load(key = "b")
        assertEquals(2, fetchCount)

        clock.advanceBy(5.minutes)
        refresher.load(key = "a", maxAge = 5.minutes)
        refresher.load(key = "b")
        assertEquals(3, fetchCount)
    }

    @Test
    fun `a clock moved back expires the data`() = runTest {
        val refresher = refresher()
        refresher.load()
        clock.advanceBy(-(60.minutes))
        refresher.load()

        assertEquals(2, fetchCount)
    }

    @Test
    fun `a failed fetch or save does not mark the data as fresh`() = runTest {
        val refresher = refresher()
        val fetchError = runCatching {
            refresher.refresh<Int>("key", force = false, fetch = { throw IOException() }, save = {})
        }.exceptionOrNull()
        assertTrue(fetchError is AppException)
        runCatching { refresher.load(save = { error("disk full") }) }

        refresher.load()

        assertEquals(2, fetchCount)
    }
}
