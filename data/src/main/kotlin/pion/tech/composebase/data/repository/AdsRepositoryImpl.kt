package pion.tech.composebase.data.repository

import android.app.Application
import android.util.Log
import android.view.View
import com.google.android.ump.ConsentInformation.ConsentStatus
import com.google.android.ump.UserMessagingPlatform
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.pion.libads.adhelper.getDisplayConfig
import com.pion.libads.adhelper.initAds
import com.pion.libads.adhelper.isAdsReadyFlow
import com.pion.libads.model.AdUnitDisplayConfig
import com.pion.libads.utils.AdsConstant
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import pion.tech.composebase.data.ads.AdsConfig
import pion.tech.composebase.domain.model.AdPlacements
import pion.tech.composebase.domain.model.LanguageDialogFlags
import pion.tech.composebase.domain.model.SplashAdFormat
import pion.tech.composebase.domain.repository.AdsRepository
import javax.inject.Inject
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** Needs Firebase: the library reads its config from Remote Config, then from the `.txt` files in assets. */
internal class AdsRepositoryImpl @Inject constructor(
    private val application: Application,
    private val config: AdsConfig,
) : AdsRepository {

    private var isInitialized = false

    /** The library works its answer out again on every call, and a screen that waits for it shows its ads late. */
    private var isLibraryReady = false

    /** NO_ID: the library can only find the current screen of a NavHostFragment, and Compose has none. */
    override fun initializeAds() {
        isInitialized = runCatching {
            initAds(
                application = application,
                admobId = config.admobAppId,
                isDebug = config.isDebug,
                navHostId = View.NO_ID,
            )
        }.onFailure { Log.w(TAG, "The app runs without ads", it) }.isSuccess
    }

    override suspend fun awaitSplashAdFormat(): SplashAdFormat? {
        if (!awaitLibraryReady()) return null
        val format = getDisplayConfig(AdPlacements.SPLASH_CONFIG).toSplashAdFormat()
        val isAllowed = format != null && awaitAdsAllowed()
        if (config.isDebug) Log.i(TAG, "Splash ad: $format, allowed by consent: $isAllowed")
        return format.takeIf { isAllowed }
    }

    override suspend fun awaitAdsAllowed(): Boolean {
        if (!awaitLibraryReady()) return false
        val consent = UserMessagingPlatform.getConsentInformation(application)
        return awaitConsent(consent::getConsentStatus, consent::canRequestAds)
    }

    /** Reads what the library has fetched. A default set here could replace the ones of the library. */
    override suspend fun awaitLanguageDialogFlags(): LanguageDialogFlags {
        if (!awaitLibraryReady()) return LanguageDialogFlags()
        val remoteConfig = FirebaseRemoteConfig.getInstance()
        return LanguageDialogFlags(
            isConfirmOn = remoteConfig.getBoolean("isEnableConfirmLanguageDialog"),
            isChangeOn = remoteConfig.getBoolean("isEnableChangeLanguageDialog"),
            changeDuration = remoteConfig.getString("maxTimeShowChangeLanguageScreen").toChangeDialogDuration(),
        )
    }

    override fun isAdOn(configName: String): Boolean = getDisplayConfig(configName)?.isOn == true

    /**
     * Suspends until the library has loaded its configs, which may never happen.
     *
     * @return false at once when the library failed to initialize.
     */
    private suspend fun awaitLibraryReady(): Boolean {
        if (isInitialized && !isLibraryReady) isLibraryReady = isAdsReadyFlow().first { it }
        return isInitialized
    }

    private companion object {
        const val TAG = "AdsRepository"
    }
}

private val CONSENT_POLL_INTERVAL = 200.milliseconds

/** On top of the 5 seconds of the library. Offline, this is what the first start waits for nothing. */
private val CONSENT_UNKNOWN_TIMEOUT = 5.seconds

private val MAX_CHANGE_DIALOG_DURATION = 15.seconds

/**
 * The library waits 5 seconds for the consent form and then reports ready, even with the form still open or
 * not loaded yet. It keeps the form's result to itself, so [status] has to be polled.
 *
 * Has no time limit while the form is open.
 *
 * @param status a [ConsentStatus] value.
 * @return whether ads may be requested now.
 */
internal suspend fun awaitConsent(status: () -> Int, canRequestAds: () -> Boolean): Boolean {
    withTimeoutOrNull(CONSENT_UNKNOWN_TIMEOUT) {
        while (status() == ConsentStatus.UNKNOWN && !canRequestAds()) delay(CONSENT_POLL_INTERVAL)
    }
    while (status() == ConsentStatus.REQUIRED) delay(CONSENT_POLL_INTERVAL)
    return canRequestAds()
}

/**
 * Milliseconds, as typed in the Firebase console. Remote Config returns an empty text for a missing key.
 * Nobody can close that dialog, so a number with too many zeros is cut to [MAX_CHANGE_DIALOG_DURATION].
 */
internal fun String.toChangeDialogDuration(): Duration =
    toLongOrNull()?.milliseconds?.coerceAtMost(MAX_CHANGE_DIALOG_DURATION) ?: LanguageDialogFlags().changeDuration

/** Null when the config is missing, turned off, or of a type the splash cannot show. */
internal fun AdUnitDisplayConfig?.toSplashAdFormat(): SplashAdFormat? = when {
    this == null || !isOn -> null
    type == AdsConstant.OPEN_APP -> SplashAdFormat.APP_OPEN
    type == AdsConstant.INTERSTITIAL -> SplashAdFormat.INTERSTITIAL
    else -> null
}
