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
    val LANGUAGE_CONFIRM = NativeAdPlacement("language_confirm", listOf("language_confirm_native"))

    val ONBOARDING_1_FIRST = NativeAdPlacement("onboard1.1", listOf("onboard1.1_native1", "onboard1.1_native2"))
    val ONBOARDING_1_REPLACEMENT = NativeAdPlacement("onboard1.2", listOf("onboard1.2_native1", "onboard1.2_native2"))
    val ONBOARDING_2 = NativeAdPlacement("onboard2", listOf("onboard2_native"))
    val ONBOARDING_3 = NativeAdPlacement("onboard3", listOf("onboard3_native"))
    val FULL_SCREEN_1_FIRST =
        NativeAdPlacement("onboardfull1.1", listOf("onboardfull1.1_native1", "onboardfull1.1_native2"))
    val FULL_SCREEN_1_REPLACEMENT =
        NativeAdPlacement("onboardfull1.2", listOf("onboardfull1.2_native1", "onboardfull1.2_native2"))
    val FULL_SCREEN_2_FIRST =
        NativeAdPlacement("onboardfull2.1", listOf("onboardfull2.1_native1", "onboardfull2.1_native2"))
    val FULL_SCREEN_2_REPLACEMENT =
        NativeAdPlacement("onboardfull2.2", listOf("onboardfull2.2_native1", "onboardfull2.2_native2"))

    const val IAP_CLOSE_CONFIG = "onboardiap-x"
    const val PRELOADED_INTERSTITIAL_SPACE_1 = "preload_interstitial_id1"
    const val PRELOADED_INTERSTITIAL_SPACE_2 = "preload_interstitial_id2"
    val AFTER_INTERSTITIAL = NativeAdPlacement("afterinterstitial", listOf("afterinterstitial_native"))
}
