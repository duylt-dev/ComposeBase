package pion.tech.composebase.testing

import kotlinx.coroutines.CompletableDeferred
import pion.tech.composebase.domain.model.LanguageDialogFlags
import pion.tech.composebase.domain.model.SplashAdFormat
import pion.tech.composebase.domain.repository.AdsRepository

class FakeAdsRepository(private val configsOn: Set<String> = emptySet()) : AdsRepository {
    /** Replace with an incomplete one while the ads library is not ready. */
    var splashAdFormat = CompletableDeferred<SplashAdFormat?>(null)

    /** Replace with an incomplete one while the consent form is open. */
    var adsAllowed = CompletableDeferred(true)

    /** Replace with an incomplete one while the ads library is not ready. */
    var languageDialogFlags = CompletableDeferred(LanguageDialogFlags())

    override fun initializeAds() = Unit

    override suspend fun awaitSplashAdFormat(): SplashAdFormat? = splashAdFormat.await()

    override suspend fun awaitAdsAllowed(): Boolean = adsAllowed.await()

    override suspend fun awaitLanguageDialogFlags(): LanguageDialogFlags = languageDialogFlags.await()

    override fun isAdOn(configName: String): Boolean = configName in configsOn

    companion object {
        val LANGUAGE_CONFIGS = setOf("language1.1", "language1.2", "language2.1", "language2.2")
        val ONBOARDING_CONFIGS =
            setOf(
                "onboard1.1",
                "onboard1.2",
                "onboard2",
                "onboard3",
                "onboardfull1.1",
                "onboardfull1.2",
                "onboardfull2.1",
                "onboardfull2.2",
                "onboardiap-x",
            )
    }
}
