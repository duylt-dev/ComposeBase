package pion.tech.composebase.data.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import org.koin.dsl.module
import pion.tech.composebase.data.local.AppDatabase
import pion.tech.composebase.data.local.dao.PostDao
import pion.tech.composebase.data.remote.NetworkConfig
import pion.tech.composebase.data.remote.api.PostApiService
import pion.tech.composebase.data.remote.createJson
import pion.tech.composebase.data.remote.createOkHttpClient
import pion.tech.composebase.data.remote.createRetrofit
import pion.tech.composebase.data.repository.PostRepositoryImpl
import pion.tech.composebase.data.repository.SettingsRepositoryImpl
import pion.tech.composebase.domain.repository.PostRepository
import pion.tech.composebase.domain.repository.SettingsRepository
import retrofit2.Retrofit

private val networkModule = module {
    single<Json> { createJson() }
    single<OkHttpClient> { createOkHttpClient(get<NetworkConfig>()) }
    single<Retrofit> { createRetrofit(get(), get(), get()) }
    single<PostApiService> { get<Retrofit>().create(PostApiService::class.java) }
}

private val localModule = module {
    single<AppDatabase> {
        Room.databaseBuilder(get<Context>(), AppDatabase::class.java, AppDatabase.NAME).build()
    }
    single<PostDao> { get<AppDatabase>().postDao() }
    single<DataStore<Preferences>> {
        val context = get<Context>()
        PreferenceDataStoreFactory.create { context.preferencesDataStoreFile("settings") }
    }
}

private val repositoryModule = module {
    single<PostRepository> { PostRepositoryImpl(get(), get()) }
    single<SettingsRepository> { SettingsRepositoryImpl(get()) }
}

/** Everything :data offers. :app must also provide a [NetworkConfig]. */
val dataModule = module {
    includes(networkModule, localModule, repositoryModule)
}
