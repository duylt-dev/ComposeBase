package pion.tech.composebase.testing

import kotlinx.coroutines.CompletableDeferred
import pion.tech.composebase.domain.model.SplashAdFormat
import pion.tech.composebase.domain.repository.AdsRepository

class FakeAdsRepository : AdsRepository {
    /** Replace with an incomplete one while the ads library is not ready. */
    var splashAdFormat = CompletableDeferred<SplashAdFormat?>(null)

    override fun initializeAds() = Unit

    override suspend fun awaitSplashAdFormat(): SplashAdFormat? = splashAdFormat.await()
}
