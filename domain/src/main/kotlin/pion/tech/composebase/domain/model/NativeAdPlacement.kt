package pion.tech.composebase.domain.model

/** One native ad. [spaceNames] are tried in order until one of them has an ad. */
data class NativeAdPlacement(val configName: String, val spaceNames: List<String>)

/** The ads of one place on a screen. A [replacement] cannot exist without the ad it replaces. */
data class AdWithReplacement(val first: NativeAdPlacement, val replacement: NativeAdPlacement?)

/** The native ads around the language list. Null: that place has no ad. */
data class LanguageAds(val top: AdWithReplacement? = null, val bottom: AdWithReplacement? = null)
