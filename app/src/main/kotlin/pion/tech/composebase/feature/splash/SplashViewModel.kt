package pion.tech.composebase.feature.splash

import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import pion.tech.composebase.core.mvi.MviViewModel
import pion.tech.composebase.domain.model.SplashAdFormat
import pion.tech.composebase.domain.usecase.AwaitLanguageAdsUseCase
import pion.tech.composebase.domain.usecase.AwaitSplashAdFormatUseCase
import javax.inject.Inject
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * Shows the logo, then one ad at most, or an interstitial with a native ad after it, then leaves exactly once:
 * a missing, broken or silent ad never keeps the user here. Other work the app needs before its first screen
 * goes next to the logo delay.
 */
@HiltViewModel
class SplashViewModel @Inject constructor(
    private val awaitSplashAdFormat: AwaitSplashAdFormatUseCase,
    private val awaitLanguageAds: AwaitLanguageAdsUseCase,
) : MviViewModel<SplashState, SplashIntent, SplashEffect>(SplashState()) {

    private var adCallbackTimeoutJob: Job? = null
    private var isNativeRequested = false

    init {
        launchSafely { preloadLanguageAdsWhenAllowed() }
        launchSafely(onError = { leaveSplash() }) {
            val logo = launch { delay(MIN_DURATION) }
            val format = withTimeoutOrNull(ADS_READY_TIMEOUT) { awaitSplashAdFormat() }
            logo.join()
            if (format == null) leaveSplash() else sendEffect(SplashEffect.ShowAd(format))
        }
    }

    /** Runs beside the splash ad, so an unanswered consent form never keeps the user here. */
    private suspend fun preloadLanguageAdsWhenAllowed() {
        val bottomAd = awaitLanguageAds().bottom ?: return
        sendEffect(SplashEffect.PreloadLanguageAds(listOfNotNull(bottomAd.first, bottomAd.replacement)))
    }

    /** Launched, because the ads library may call back on another thread. */
    override fun onIntent(intent: SplashIntent) {
        launchSafely {
            when (intent) {
                is SplashIntent.AdLoadStarted -> {
                    if (intent.format == SplashAdFormat.NATIVE_INTERSTITIAL) isNativeRequested = true
                    startAdCallbackTimeout()
                }
                is SplashIntent.AdOpened -> adCallbackTimeoutJob?.cancel()
                is SplashIntent.AdClosedOrFailed -> showNextAdOrLeaveSplash(closedAd = intent.format)
            }
        }
    }

    /**
     * Starts with the request, not with the effect: the effect waits while the app is in the background, and
     * leaving during that time would let the ad open over the next screen.
     */
    private fun startAdCallbackTimeout() {
        adCallbackTimeoutJob = launchSafely {
            delay(AD_CALLBACK_TIMEOUT)
            leaveSplash()
        }
    }

    /** Only the interstitial has a next ad. */
    private fun showNextAdOrLeaveSplash(closedAd: SplashAdFormat) {
        when (closedAd) {
            SplashAdFormat.INTERSTITIAL -> requestNativeAfterInterstitial()
            SplashAdFormat.APP_OPEN, SplashAdFormat.NATIVE_INTERSTITIAL -> leaveSplash()
        }
    }

    /** At most once, and never after leaving: a late callback must not open an ad over the next screen. */
    private fun requestNativeAfterInterstitial() {
        if (!currentState.isLoading || isNativeRequested) return
        isNativeRequested = true
        adCallbackTimeoutJob?.cancel()
        sendEffect(SplashEffect.ShowAd(SplashAdFormat.NATIVE_INTERSTITIAL))
    }

    /** Only the first call counts: late and repeated ad callbacks must not navigate again. */
    private fun leaveSplash() {
        if (!currentState.isLoading) return
        setState { copy(isLoading = false) }
        sendEffect(SplashEffect.NavigateNext)
    }

    companion object {
        /** Long enough for the logo to be read, even when there is nothing to load. */
        val MIN_DURATION: Duration = 2.seconds

        /** For Remote Config, the consent form and the ads SDK together. */
        val ADS_READY_TIMEOUT: Duration = 19.seconds

        /** Given to the ads library, which reports a failure when it passes. */
        val AD_LOAD_TIMEOUT: Duration = 15.seconds

        /** Shorter than [AD_LOAD_TIMEOUT]: the native ad has been loading since the interstitial was requested. */
        val NATIVE_LOAD_TIMEOUT: Duration = 5.seconds

        /** Only passes when the library reports nothing at all, so it is longer than [AD_LOAD_TIMEOUT]. */
        val AD_CALLBACK_TIMEOUT: Duration = AD_LOAD_TIMEOUT + 1.seconds
    }
}
