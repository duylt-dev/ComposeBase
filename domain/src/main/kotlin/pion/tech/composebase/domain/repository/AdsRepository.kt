package pion.tech.composebase.domain.repository

import pion.tech.composebase.domain.model.SplashAdFormat

/** Everything the app knows about ads, except showing them: that needs an Activity. */
interface AdsRepository {
    /**
     * Starts the ads library, which goes on to the network and may open the consent form.
     * Call once, when the app process starts. A failure is logged and leaves the app without ads.
     */
    fun initializeAds()

    /**
     * Suspends until the library is ready and the user has answered the consent form. Either may never
     * happen, so the caller sets the time limit.
     *
     * @return null when ads are off, not allowed by the user, or failed to initialize.
     */
    suspend fun awaitSplashAdFormat(): SplashAdFormat?
}
