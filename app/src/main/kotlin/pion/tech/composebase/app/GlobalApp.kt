package pion.tech.composebase.app

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import pion.tech.composebase.BuildConfig
import pion.tech.composebase.domain.repository.AdsRepository
import timber.log.Timber
import javax.inject.Inject
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

@HiltAndroidApp
class GlobalApp : Application() {

    @Inject lateinit var adsRepository: AdsRepository

    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.DEBUG) Timber.plant(Timber.DebugTree())
        adsRepository.initializeAds()
    }

    companion object {
        /** How long API data stays fresh in release builds. Debug builds always call the API. */
        val CACHE_MAX_AGE: Duration = 30.minutes
    }
}
