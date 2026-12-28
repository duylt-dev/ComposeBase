package pion.tech.composebase.data.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import pion.tech.composebase.data.local.AppDatabase
import pion.tech.composebase.data.local.RoomTransactionRunner
import pion.tech.composebase.data.local.TransactionRunner
import pion.tech.composebase.data.local.dao.CacheMetadataDao
import pion.tech.composebase.data.local.dao.PostDao
import pion.tech.composebase.data.remote.NetworkConfig
import pion.tech.composebase.data.remote.api.PostApiService
import pion.tech.composebase.data.remote.createJson
import pion.tech.composebase.data.remote.createOkHttpClient
import pion.tech.composebase.data.remote.createRetrofit
import pion.tech.composebase.data.repository.AdsRepositoryImpl
import pion.tech.composebase.data.repository.LanguageRepositoryImpl
import pion.tech.composebase.data.repository.PostRepositoryImpl
import pion.tech.composebase.data.repository.PremiumStatusRepositoryImpl
import pion.tech.composebase.data.repository.SettingsRepositoryImpl
import pion.tech.composebase.domain.repository.AdsRepository
import pion.tech.composebase.domain.repository.LanguageRepository
import pion.tech.composebase.domain.repository.PostRepository
import pion.tech.composebase.domain.repository.PremiumStatusRepository
import pion.tech.composebase.domain.repository.SettingsRepository
import retrofit2.Retrofit
import java.time.Clock
import javax.inject.Singleton

/** :app must also provide [NetworkConfig], `CacheConfig` and `AdsConfig`. */
@Module
@InstallIn(SingletonComponent::class)
internal object NetworkModule {
    @Provides
    @Singleton
    fun provideJson(): Json = createJson()

    @Provides
    @Singleton
    fun provideOkHttpClient(config: NetworkConfig): OkHttpClient = createOkHttpClient(config)

    @Provides
    @Singleton
    fun provideRetrofit(config: NetworkConfig, client: OkHttpClient, json: Json): Retrofit =
        createRetrofit(config, client, json)

    @Provides
    @Singleton
    fun providePostApiService(retrofit: Retrofit): PostApiService =
        retrofit.create(PostApiService::class.java)
}

@Module
@InstallIn(SingletonComponent::class)
internal object LocalModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, AppDatabase.NAME).build()

    @Provides
    fun providePostDao(database: AppDatabase): PostDao = database.postDao()

    @Provides
    fun provideCacheMetadataDao(database: AppDatabase): CacheMetadataDao = database.cacheMetadataDao()

    /** Must stay a singleton: DataStore throws when one file has two instances. */
    @Provides
    @Singleton
    fun provideDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create { context.preferencesDataStoreFile("settings") }

    @Provides
    fun provideClock(): Clock = Clock.systemUTC()
}

@Module
@InstallIn(SingletonComponent::class)
internal interface BindingModule {
    @Binds
    fun bindTransactionRunner(impl: RoomTransactionRunner): TransactionRunner

    @Binds
    @Singleton
    fun bindPostRepository(impl: PostRepositoryImpl): PostRepository

    @Binds
    @Singleton
    fun bindSettingsRepository(impl: SettingsRepositoryImpl): SettingsRepository

    /** Must stay a singleton: it remembers whether the ads library was initialized. */
    @Binds @Singleton
    fun bindAdsRepository(impl: AdsRepositoryImpl): AdsRepository

    @Binds fun bindPremiumStatusRepository(impl: PremiumStatusRepositoryImpl): PremiumStatusRepository

    @Binds fun bindLanguageRepository(impl: LanguageRepositoryImpl): LanguageRepository
}
