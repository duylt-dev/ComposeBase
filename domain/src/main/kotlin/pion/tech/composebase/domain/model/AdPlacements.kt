package pion.tech.composebase.domain.model

/** Names shared with `config_show_ads` (configs) and `admob_id` (spaces), in assets and in Remote Config. */
object AdPlacements {
    const val SPLASH_CONFIG = "splash"
    const val SPLASH_APP_OPEN_SPACE = "splash_openad"
    const val SPLASH_INTERSTITIAL_SPACE = "splash_interstitial"
    const val SPLASH_AFTER_INTER_CONFIG = "splash_afterinter"
    const val SPLASH_AFTER_INTER_NATIVE_SPACE = "splash_afterinter_native"

    val LANGUAGE_BOTTOM_FIRST = NativeAdPlacement("language1.1", listOf("language1.1_native1", "language1.1_native2"))
    val LANGUAGE_BOTTOM_REPLACEMENT =
        NativeAdPlacement("language1.2", listOf("language1.2_native1", "language1.2_native2"))
    val LANGUAGE_TOP_FIRST = NativeAdPlacement("language2.1", listOf("language2.1_native"))
    val LANGUAGE_TOP_REPLACEMENT = NativeAdPlacement("language2.2", listOf("language2.2_native"))
}
