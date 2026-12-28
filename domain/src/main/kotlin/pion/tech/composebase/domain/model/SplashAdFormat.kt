package pion.tech.composebase.domain.model

/** The full-screen ad shown while the app opens. */
enum class SplashAdFormat {
    APP_OPEN,
    INTERSTITIAL,

    /** Only follows [INTERSTITIAL]; the config cannot ask for it. */
    NATIVE_INTERSTITIAL,
}
