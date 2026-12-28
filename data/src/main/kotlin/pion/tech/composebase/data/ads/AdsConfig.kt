package pion.tech.composebase.data.ads

/**
 * Supplied by :app, so this module never depends on the app's BuildConfig.
 *
 * @property isDebug the library then uses Google's test IDs for every ad, and asks for consent as in Europe.
 */
data class AdsConfig(val admobAppId: String, val isDebug: Boolean)
