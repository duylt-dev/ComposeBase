package pion.tech.composebase.domain

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import pion.tech.composebase.domain.model.LanguageDialog
import pion.tech.composebase.domain.model.LanguageDialogFlags
import pion.tech.composebase.domain.usecase.AwaitLanguageDialogUseCase
import pion.tech.composebase.domain.usecase.ObserveIsPremiumUseCase
import pion.tech.composebase.testing.FakeAdsRepository
import pion.tech.composebase.testing.FakePremiumStatusRepository
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

class AwaitLanguageDialogUseCaseTest {
    private suspend fun dialog(flags: LanguageDialogFlags, isPremium: Boolean = false) =
        AwaitLanguageDialogUseCase(
            FakeAdsRepository().apply { languageDialogFlags = CompletableDeferred(flags) },
            ObserveIsPremiumUseCase(FakePremiumStatusRepository(isPremium)),
        )()

    @Test
    fun `confirm wins over change`() = runTest {
        assertEquals(LanguageDialog.Confirm, dialog(LanguageDialogFlags(isConfirmOn = true, isChangeOn = true)))
    }

    @Test
    fun `change needs time to show`() = runTest {
        val change = LanguageDialogFlags(isChangeOn = true, changeDuration = 3.seconds)
        assertEquals(LanguageDialog.Change(3.seconds), dialog(change))
        assertNull(dialog(change.copy(changeDuration = Duration.ZERO)))
    }

    @Test
    fun `no dialog when both are off or for Premium users`() = runTest {
        assertNull(dialog(LanguageDialogFlags()))
        assertNull(dialog(LanguageDialogFlags(isConfirmOn = true), isPremium = true))
    }
}
