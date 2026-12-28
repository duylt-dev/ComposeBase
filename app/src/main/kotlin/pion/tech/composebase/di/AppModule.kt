package pion.tech.composebase.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import pion.tech.composebase.BuildConfig
import pion.tech.composebase.app.GlobalApp
import pion.tech.composebase.data.ads.AdsConfig
import pion.tech.composebase.data.cache.CacheConfig
import pion.tech.composebase.data.remote.NetworkConfig

/** App-level configuration that :data needs but cannot read by itself. */
@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    fun provideNetworkConfig() =
        NetworkConfig(baseUrl = BuildConfig.BASE_URL, isLoggingEnabled = BuildConfig.DEBUG)

    @Provides
    fun provideCacheConfig() =
        CacheConfig(isEnabled = !BuildConfig.DEBUG, defaultMaxAge = GlobalApp.CACHE_MAX_AGE)

    @Provides fun provideAdsConfig() = AdsConfig(admobAppId = BuildConfig.ADMOB_APP_ID, isDebug = BuildConfig.DEBUG)
}
