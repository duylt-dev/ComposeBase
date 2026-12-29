package pion.tech.composebase.domain

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import pion.tech.composebase.domain.model.AdPlacements.LANGUAGE_BOTTOM_FIRST
import pion.tech.composebase.domain.model.AdPlacements.LANGUAGE_BOTTOM_REPLACEMENT
import pion.tech.composebase.domain.model.AdPlacements.LANGUAGE_CONFIRM
import pion.tech.composebase.domain.model.AdPlacements.LANGUAGE_TOP_FIRST
import pion.tech.composebase.domain.model.AdPlacements.LANGUAGE_TOP_REPLACEMENT
import pion.tech.composebase.domain.model.AdWithReplacement
import pion.tech.composebase.domain.model.LanguageAds
import pion.tech.composebase.domain.usecase.AwaitLanguageAdsUseCase
import pion.tech.composebase.domain.usecase.ObserveIsPremiumUseCase
import pion.tech.composebase.testing.FakeAdsRepository
import pion.tech.composebase.testing.FakeAdsRepository.Companion.LANGUAGE_CONFIGS
import pion.tech.composebase.testing.FakePremiumStatusRepository

class AwaitLanguageAdsUseCaseTest {
    private suspend fun languageAds(configsOn: Set<String>, isAllowed: Boolean = true, isPremium: Boolean = false) =
        AwaitLanguageAdsUseCase(
            FakeAdsRepository(configsOn).apply { adsAllowed = CompletableDeferred(isAllowed) },
            ObserveIsPremiumUseCase(FakePremiumStatusRepository(isPremium)),
        )()

    @Test
    fun `both places get both ads`() = runTest {
        val expected =
            LanguageAds(
                top = AdWithReplacement(LANGUAGE_TOP_FIRST, LANGUAGE_TOP_REPLACEMENT),
                bottom = AdWithReplacement(LANGUAGE_BOTTOM_FIRST, LANGUAGE_BOTTOM_REPLACEMENT),
            )
        assertEquals(expected, languageAds(LANGUAGE_CONFIGS))
    }

    @Test
    fun `no replacement without the first ad`() = runTest {
        assertEquals(LanguageAds(), languageAds(setOf("language1.2", "language2.2")))
    }

    @Test
    fun `the first ad works without a replacement`() = runTest {
        val expected =
            LanguageAds(
                top = AdWithReplacement(LANGUAGE_TOP_FIRST, null),
                bottom = AdWithReplacement(LANGUAGE_BOTTOM_FIRST, null),
            )
        assertEquals(expected, languageAds(setOf("language1.1", "language2.1")))
    }

    @Test
    fun `the confirm dialog has its own ad`() = runTest {
        assertEquals(LanguageAds(confirm = LANGUAGE_CONFIRM), languageAds(setOf("language_confirm")))
    }

    @Test
    fun `no ads for Premium users or without consent`() = runTest {
        assertEquals(LanguageAds(), languageAds(LANGUAGE_CONFIGS, isPremium = true))
        assertEquals(LanguageAds(), languageAds(LANGUAGE_CONFIGS, isAllowed = false))
    }
}
