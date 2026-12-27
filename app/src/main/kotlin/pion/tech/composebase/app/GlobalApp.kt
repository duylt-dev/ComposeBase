package pion.tech.composebase.app

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import pion.tech.composebase.BuildConfig
import timber.log.Timber

@HiltAndroidApp
class GlobalApp : Application() {

    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.DEBUG) Timber.plant(Timber.DebugTree())
    }

    companion object {
        /** How long API data stays fresh in release builds. Debug builds always call the API. */
        val CACHE_MAX_AGE: Duration = 30.minutes
    }
}
