package pion.tech.composebase.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import pion.tech.composebase.feature.iap.IapRoute
import pion.tech.composebase.feature.language.LanguageRoute
import pion.tech.composebase.feature.onboarding.OnboardingRoute
import pion.tech.composebase.feature.postdetail.PostDetailRoute
import pion.tech.composebase.feature.posts.PostsRoute
import pion.tech.composebase.feature.settings.SettingsRoute
import pion.tech.composebase.feature.splash.SplashRoute

/** The only place that knows how screens connect. Routes receive plain callbacks. */
@Composable
fun AppNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
) {
    NavHost(
        navController = navController,
        startDestination = SplashDestination,
        modifier = modifier,
    ) {
        openingFlow(navController)
        mainScreens(navController)
    }
}

/**
 * Splash, language, onboarding, paywall, Home: on every launch.
 *
 * Each step replaces the previous one, so Back never returns to a finished step. To skip steps for
 * returning or paying users, let SplashViewModel decide and give SplashRoute one callback per target.
 */
private fun NavGraphBuilder.openingFlow(navController: NavHostController) {
    composable<SplashDestination> { entry ->
        SplashRoute(onFinish = { navController.replaceFrom(entry, LanguageDestination()) })
    }
    composable<LanguageDestination> { entry ->
        if (entry.toRoute<LanguageDestination>().isFromSettings) {
            val goBack = { navController.navigateBackFrom(entry) }
            LanguageRoute(onFinish = goBack, onNavigateBack = goBack)
        } else {
            LanguageRoute(onFinish = { navController.replaceFrom(entry, OnboardingDestination) })
        }
    }
    composable<OnboardingDestination> { entry ->
        OnboardingRoute(onFinish = { navController.replaceFrom(entry, IapDestination()) })
    }
    composable<IapDestination> { entry ->
        val isFromSettings = entry.toRoute<IapDestination>().isFromSettings
        IapRoute(
            onClose = {
                if (isFromSettings) {
                    navController.navigateBackFrom(entry)
                } else {
                    navController.replaceFrom(entry, PostsDestination)
                }
            },
            isInOpeningFlow = !isFromSettings,
        )
    }
}

private fun NavGraphBuilder.mainScreens(navController: NavHostController) {
    composable<PostsDestination> { entry ->
        PostsRoute(
            onNavigateToDetail = { navController.navigateFrom(entry, PostDetailDestination(it)) },
            onNavigateToSettings = { navController.navigateFrom(entry, SettingsDestination) },
        )
    }
    composable<PostDetailDestination> { entry ->
        PostDetailRoute(
            postId = entry.toRoute<PostDetailDestination>().postId,
            onNavigateBack = { navController.navigateBackFrom(entry) },
        )
    }
    composable<SettingsDestination> { entry ->
        SettingsRoute(
            onNavigateBack = { navController.navigateBackFrom(entry) },
            onNavigateToPremium = { navController.navigateFrom(entry, IapDestination(isFromSettings = true)) },
            onNavigateToLanguage = { navController.navigateFrom(entry, LanguageDestination(isFromSettings = true)) },
        )
    }
}
