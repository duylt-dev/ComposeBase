package pion.tech.composebase.data.repository

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Test

class PremiumStatusRepositoryImplTest {

    /** As in a build without Firebase, where the ads library throws instead of answering. */
    @Test
    fun `nobody is Premium while the ads library is not initialized`() = runTest {
        assertFalse(PremiumStatusRepositoryImpl().observeIsPremium().first())
    }
}
