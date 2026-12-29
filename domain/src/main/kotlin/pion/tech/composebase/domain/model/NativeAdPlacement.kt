package pion.tech.composebase.domain.model

/** One native ad. [spaceNames] are tried in order until one of them has an ad. */
data class NativeAdPlacement(val configName: String, val spaceNames: List<String>)

/** The ads of one place on a screen. A [replacement] cannot exist without the ad it replaces. */
data class AdWithReplacement(val first: NativeAdPlacement, val replacement: NativeAdPlacement?)

/** The native ads of the language screen. Null: that place has no ad. [confirm] is in the confirm dialog. */
data class LanguageAds(
    val top: AdWithReplacement? = null,
    val bottom: AdWithReplacement? = null,
    val confirm: NativeAdPlacement? = null,
)

/**
 * The ads from the first onboarding page to the paywall. Null: that place has no ad, and a full-screen place
 * without an ad has no page either.
 *
 * @property hasIapCloseAd whether closing the paywall shows an interstitial.
 */
data class OnboardingAds(
    val page1: AdWithReplacement? = null,
    val page2: AdWithReplacement? = null,
    val page3: AdWithReplacement? = null,
    val fullScreen1: AdWithReplacement? = null,
    val fullScreen2: AdWithReplacement? = null,
    val hasIapCloseAd: Boolean = false,
)

/** The ad to show now. Null when this place has none, or when it is one of [closedOrFailedAds]. */
fun AdWithReplacement?.currentAd(
    isReplaced: Boolean,
    closedOrFailedAds: Collection<NativeAdPlacement>,
): NativeAdPlacement? {
    val placement = if (isReplaced) this?.replacement else this?.first
    return placement?.takeUnless { it in closedOrFailedAds }
}
