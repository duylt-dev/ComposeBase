package pion.tech.composebase.di

import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import pion.tech.composebase.BuildConfig
import pion.tech.composebase.app.MainViewModel
import pion.tech.composebase.data.di.dataModule
import pion.tech.composebase.data.remote.NetworkConfig
import pion.tech.composebase.domain.usecase.ObservePostUseCase
import pion.tech.composebase.domain.usecase.ObservePostsUseCase
import pion.tech.composebase.domain.usecase.ObserveThemeModeUseCase
import pion.tech.composebase.domain.usecase.RefreshPostsUseCase
import pion.tech.composebase.domain.usecase.SetThemeModeUseCase
import pion.tech.composebase.feature.postdetail.PostDetailViewModel
import pion.tech.composebase.feature.posts.PostsViewModel
import pion.tech.composebase.feature.settings.SettingsViewModel

private val configModule = module {
    single { NetworkConfig(baseUrl = BuildConfig.BASE_URL, isLoggingEnabled = BuildConfig.DEBUG) }
}

private val useCaseModule = module {
    factoryOf(::ObservePostsUseCase)
    factoryOf(::ObservePostUseCase)
    factoryOf(::RefreshPostsUseCase)
    factoryOf(::ObserveThemeModeUseCase)
    factoryOf(::SetThemeModeUseCase)
}

private val viewModelModule = module {
    viewModelOf(::MainViewModel)
    viewModelOf(::PostsViewModel)
    viewModelOf(::SettingsViewModel)
    viewModel { (postId: Int) -> PostDetailViewModel(postId, get()) }
}

/** The whole dependency graph of the app. */
val appModule = module {
    includes(configModule, dataModule, useCaseModule, viewModelModule)
}
