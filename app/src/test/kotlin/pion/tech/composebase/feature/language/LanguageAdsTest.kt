package pion.tech.composebase.feature.language

import app.cash.turbine.test
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import pion.tech.composebase.domain.model.AdPlacements.LANGUAGE_BOTTOM_FIRST
import pion.tech.composebase.domain.model.AdPlacements.LANGUAGE_BOTTOM_REPLACEMENT
import pion.tech.composebase.domain.model.AdPlacements.LANGUAGE_TOP_FIRST
import pion.tech.composebase.domain.model.AdPlacements.LANGUAGE_TOP_REPLACEMENT
import pion.tech.composebase.domain.model.NativeAdPlacement
import pion.tech.composebase.domain.usecase.AwaitLanguageAdsUseCase
import pion.tech.composebase.domain.usecase.AwaitLanguageDialogUseCase
import pion.tech.composebase.domain.usecase.AwaitOnboardingAdsUseCase
import pion.tech.composebase.domain.usecase.GetLanguagesUseCase
import pion.tech.composebase.domain.usecase.GetSelectedLanguageUseCase
import pion.tech.composebase.domain.usecase.ObserveIsPremiumUseCase
import pion.tech.composebase.domain.usecase.SetLanguageUseCase
import pion.tech.composebase.testing.FakeAdsRepository
import pion.tech.composebase.testing.FakeAdsRepository.Companion.LANGUAGE_CONFIGS
import pion.tech.composebase.testing.FakeLanguageRepository
import pion.tech.composebase.testing.FakePremiumStatusRepository
import pion.tech.composebase.testing.MainDispatcherRule

class LanguageAdsTest {

    @get:Rule val mainDispatcher = MainDispatcherRule()

    private val languages = FakeLanguageRepository()
    private val ads = FakeAdsRepository(LANGUAGE_CONFIGS)
    private val viewModel by lazy { createLanguageViewModel(languages, ads) }

    private fun assertAds(top: NativeAdPlacement?, bottom: NativeAdPlacement?) {
        assertEquals(top, viewModel.state.value.topAd)
        assertEquals(bottom, viewModel.state.value.bottomAd)
    }

    @Test
    fun `picking a language replaces both ads once`() {
        assertAds(LANGUAGE_TOP_FIRST, LANGUAGE_BOTTOM_FIRST)
        listOf("vi", "en").forEach {
            viewModel.onIntent(LanguageIntent.LanguageClicked(it))
            assertAds(LANGUAGE_TOP_REPLACEMENT, LANGUAGE_BOTTOM_REPLACEMENT)
        }
    }

    @Test
    fun `clicking an ad replaces both ads`() {
        viewModel.onIntent(LanguageIntent.AdClicked)
        assertAds(LANGUAGE_TOP_REPLACEMENT, LANGUAGE_BOTTOM_REPLACEMENT)
    }

    @Test
    fun `a failed first ad still gets its replacement`() {
        viewModel.onIntent(LanguageIntent.AdClosedOrFailed(LANGUAGE_BOTTOM_FIRST))
        assertAds(LANGUAGE_TOP_FIRST, null)

        viewModel.onIntent(LanguageIntent.LanguageClicked("vi"))
        viewModel.onIntent(LanguageIntent.AdClosedOrFailed(LANGUAGE_BOTTOM_FIRST))
        assertAds(LANGUAGE_TOP_REPLACEMENT, LANGUAGE_BOTTOM_REPLACEMENT)
    }

    @Test
    fun `a closed replacement stays away`() {
        viewModel.onIntent(LanguageIntent.LanguageClicked("vi"))
        viewModel.onIntent(LanguageIntent.AdClosedOrFailed(LANGUAGE_BOTTOM_REPLACEMENT))
        viewModel.onIntent(LanguageIntent.LanguageClicked("en"))
        assertAds(LANGUAGE_TOP_REPLACEMENT, null)
    }

    @Test
    fun `late consent brings the ads, and a language can be picked before it`() {
        ads.adsAllowed = CompletableDeferred()
        viewModel.onIntent(LanguageIntent.LanguageClicked("vi"))
        assertAds(null, null)
        assertTrue(viewModel.state.value.canContinue)

        ads.adsAllowed.complete(true)
        assertAds(LANGUAGE_TOP_REPLACEMENT, LANGUAGE_BOTTOM_REPLACEMENT)
    }

    @Test
    fun `no ads from the start of the save, and they return when it fails`() {
        languages.saveResult = CompletableDeferred()
        viewModel.onIntent(LanguageIntent.LanguageClicked("vi"))
        viewModel.onIntent(LanguageIntent.ContinueClicked)
        assertAds(null, null)

        languages.saveResult.completeExceptionally(IllegalStateException())
        assertAds(LANGUAGE_TOP_REPLACEMENT, LANGUAGE_BOTTOM_REPLACEMENT)
    }

    @Test
    fun `no ads after the language is saved`() {
        viewModel.onIntent(LanguageIntent.LanguageClicked("vi"))
        viewModel.onIntent(LanguageIntent.ContinueClicked)
        assertAds(null, null)
    }

    @Test
    fun `the replacement at the top is preloaded once`() = runTest {
        viewModel.effects.test {
            assertEquals(LanguageEffect.PreloadAd(LANGUAGE_TOP_REPLACEMENT), awaitItem())
            viewModel.onIntent(LanguageIntent.LanguageClicked("vi"))
            expectNoEvents()
        }
    }
}

/** No ad config is on by default. */
internal fun createLanguageViewModel(
    languages: FakeLanguageRepository,
    ads: FakeAdsRepository = FakeAdsRepository(),
    isPremium: Boolean = false,
): LanguageViewModel {
    val observeIsPremium = ObserveIsPremiumUseCase(FakePremiumStatusRepository(isPremium))
    return LanguageViewModel(
        GetLanguagesUseCase(languages),
        GetSelectedLanguageUseCase(languages),
        SetLanguageUseCase(languages),
        AwaitLanguageAdsUseCase(ads, observeIsPremium),
        AwaitLanguageDialogUseCase(ads, observeIsPremium),
        AwaitOnboardingAdsUseCase(ads, observeIsPremium),
    )
}
