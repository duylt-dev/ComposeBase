package pion.tech.composebase.feature.splash

import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import pion.tech.composebase.core.mvi.MviViewModel
import pion.tech.composebase.domain.usecase.AwaitSplashAdFormatUseCase
import javax.inject.Inject
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * Shows the logo, then at most one ad, then leaves exactly once: a missing, broken or silent ad never keeps
 * the user here. Other work the app needs before its first screen goes next to the logo delay.
 */
@HiltViewModel
class SplashViewModel @Inject constructor(
    private val awaitSplashAdFormat: AwaitSplashAdFormatUseCase,
) : MviViewModel<SplashState, SplashIntent, SplashEffect>(SplashState()) {

    private var adCallbackTimeoutJob: Job? = null

    init {
        launchSafely(onError = { leaveSplash() }) {
            val logo = launch { delay(MIN_DURATION) }
            val format = withTimeoutOrNull(ADS_READY_TIMEOUT) { awaitSplashAdFormat() }
            logo.join()
            if (format == null) leaveSplash() else sendEffect(SplashEffect.ShowAd(format))
        }
    }

    /** Launched, because the ads library may call back on another thread. */
    override fun onIntent(intent: SplashIntent) {
        launchSafely {
            when (intent) {
                SplashIntent.AdRequested -> startAdCallbackTimeout()
                SplashIntent.AdShown -> adCallbackTimeoutJob?.cancel()
                SplashIntent.AdFinished -> leaveSplash()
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

        /** Only passes when the library reports nothing at all, so it is longer than [AD_LOAD_TIMEOUT]. */
        val AD_CALLBACK_TIMEOUT: Duration = AD_LOAD_TIMEOUT + 1.seconds
    }
}
