package pion.tech.composebase.data.remote

/** Supplied by :app, so this module never depends on the app's BuildConfig. */
data class NetworkConfig(
    /** Must end with "/". */
    val baseUrl: String,
    /** Logs full request and response bodies. Debug builds only. */
    val isLoggingEnabled: Boolean,
)
