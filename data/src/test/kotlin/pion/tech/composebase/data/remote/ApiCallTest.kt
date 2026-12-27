package pion.tech.composebase.data.remote

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class ApiCallTest {

    @Test
    fun `success passes the value through`() = runTest {
        assertEquals(42, apiCall { 42 })
    }

    @Test
    fun `cancellation is rethrown, never mapped`() = runTest {
        val cancellation = CancellationException("cancelled")
        val caught = runCatching { apiCall<Unit> { throw cancellation } }.exceptionOrNull()

        assertSame(cancellation, caught)
    }
}
