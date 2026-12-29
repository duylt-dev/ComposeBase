package pion.tech.composebase.feature.onboarding

import pion.tech.composebase.core.mvi.UiEffect
import pion.tech.composebase.core.mvi.UiIntent
import pion.tech.composebase.core.mvi.UiState
import pion.tech.composebase.domain.model.AdWithReplacement
import pion.tech.composebase.domain.model.NativeAdPlacement
import pion.tech.composebase.domain.model.OnboardingAds
import pion.tech.composebase.domain.model.currentAd

/** In display order. Text and picture of the content pages are in `OnboardingPageContent.kt`. */
enum class OnboardingPage(val type: OnboardingPageType) {
    WELCOME(OnboardingPageType.CONTENT),
    OFFLINE(OnboardingPageType.CONTENT),
    FULL_SCREEN_AD_1(OnboardingPageType.FULL_SCREEN_AD),
    PERSONAL(OnboardingPageType.CONTENT),
    FULL_SCREEN_AD_2(OnboardingPageType.FULL_SCREEN_AD),
    PREMIUM(OnboardingPageType.PREMIUM),
}

enum class OnboardingPageType {
    CONTENT,
    FULL_SCREEN_AD,
    PREMIUM,
}

data class OnboardingState(
    val currentPage: OnboardingPage = OnboardingPage.WELCOME,
    val ads: OnboardingAds = OnboardingAds(),
    val pagesWithReplacedAd: Set<OnboardingPage> = emptySet(),
    val closedOrFailedAds: Set<NativeAdPlacement> = emptySet(),
) : UiState {
    /** A full-screen ad page is here only while it has an ad, so nobody meets an empty page. */
    val pages: List<OnboardingPage>
        get() = OnboardingPage.entries.filter { it.type != OnboardingPageType.FULL_SCREEN_AD || adOn(it) != null }

    /** The paywall handles Back itself, and the first page leaves the app. */
    val canGoBack: Boolean
        get() = currentPage != OnboardingPage.WELCOME && currentPage != OnboardingPage.PREMIUM

    /** The ad to draw on [page] now. Null when it has none, or lost it. */
    fun adOn(page: OnboardingPage): NativeAdPlacement? =
        ads.of(page).currentAd(isReplaced = page in pagesWithReplacedAd, closedOrFailedAds)
}

internal fun OnboardingAds.of(page: OnboardingPage): AdWithReplacement? =
    when (page) {
        OnboardingPage.WELCOME -> page1
        OnboardingPage.OFFLINE -> page2
        OnboardingPage.FULL_SCREEN_AD_1 -> fullScreen1
        OnboardingPage.PERSONAL -> page3
        OnboardingPage.FULL_SCREEN_AD_2 -> fullScreen2
        OnboardingPage.PREMIUM -> null
    }

sealed interface OnboardingIntent : UiIntent {
    /** The page that fills most of the screen changed, by a swipe, a requested scroll or a dropped page. */
    data class PageShown(val page: OnboardingPage) : OnboardingIntent

    data object NextClicked : OnboardingIntent
    data object BackClicked : OnboardingIntent

    data class AdClicked(val page: OnboardingPage) : OnboardingIntent

    /** [placement] failed to load, or the library closed it after a tap. */
    data class AdClosedOrFailed(val placement: NativeAdPlacement) : OnboardingIntent
}

/** Pages, not indexes: an index changes when an ad page is added or dropped. */
sealed interface OnboardingEffect : UiEffect {
    data class ScrollToPage(val page: OnboardingPage) : OnboardingEffect

    /** Requests an ad that a later page shows. */
    data class PreloadAd(val placement: NativeAdPlacement) : OnboardingEffect

    /** Requests the interstitial that closing the paywall shows. */
    data object PreloadIapCloseAd : OnboardingEffect
}
