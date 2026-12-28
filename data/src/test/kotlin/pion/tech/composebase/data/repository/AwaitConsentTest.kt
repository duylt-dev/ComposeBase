package pion.tech.composebase.data.repository

import com.google.android.ump.ConsentInformation.ConsentStatus
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class AwaitConsentTest {
    private var status = ConsentStatus.UNKNOWN

    private fun TestScope.consent() = async {
        awaitConsent(status = { status }, canRequestAds = { status in ANSWERED })
    }

    @Test
    fun `an open form is waited for`() = runTest {
        status = ConsentStatus.REQUIRED
        val consent = consent()
        advanceTimeBy(60.seconds)
        assertFalse(consent.isCompleted)

        status = ConsentStatus.OBTAINED
        assertTrue(consent.await())
    }

    @Test
    fun `a slow answer from Google is waited for`() = runTest {
        val consent = consent()
        advanceTimeBy(3.seconds)
        assertFalse(consent.isCompleted)

        status = ConsentStatus.NOT_REQUIRED
        assertTrue(consent.await())
    }

    @Test
    fun `no ad when Google does not answer`() = runTest {
        val consent = consent()
        advanceTimeBy(6.seconds)
        runCurrent()
        assertTrue(consent.isCompleted)
        assertFalse(consent.await())
    }

    private companion object {
        val ANSWERED = setOf(ConsentStatus.NOT_REQUIRED, ConsentStatus.OBTAINED)
    }
}
