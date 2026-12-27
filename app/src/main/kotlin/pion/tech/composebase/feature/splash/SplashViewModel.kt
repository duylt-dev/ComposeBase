package pion.tech.composebase.feature.splash

import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import pion.tech.composebase.core.mvi.MviViewModel
import javax.inject.Inject
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** Work the app needs before its first screen (remote config, ads, purchases) goes next to the delay. */
@HiltViewModel
class SplashViewModel @Inject constructor() :
    MviViewModel<SplashState, SplashIntent, SplashEffect>(SplashState()) {

    init {
        launchSafely {
            delay(MIN_DURATION)
            setState { copy(isLoading = false) }
            sendEffect(SplashEffect.NavigateNext)
        }
    }

    override fun onIntent(intent: SplashIntent) = Unit

    companion object {
        /** Long enough for the logo to be read, even when there is nothing to load. */
        val MIN_DURATION: Duration = 2.seconds
    }
}
