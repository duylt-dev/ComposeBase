package pion.tech.composebase.data.cache

import kotlin.time.Duration

/** Supplied by :app, so this module never depends on the app's BuildConfig. */
data class CacheConfig(
    /** When false every refresh calls the API. Stored data is still shown. */
    val isEnabled: Boolean,
    /** Used by every repository that does not pass its own `maxAge`. */
    val defaultMaxAge: Duration,
)
