package pion.tech.composebase.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import pion.tech.composebase.feature.postdetail.PostDetailRoute
import pion.tech.composebase.feature.posts.PostsRoute
import pion.tech.composebase.feature.settings.SettingsRoute

/** The only place that knows how screens connect. Routes receive plain callbacks. */
@Composable
fun AppNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
) {
    NavHost(
        navController = navController,
        startDestination = PostsDestination,
        modifier = modifier,
    ) {
        composable<PostsDestination> {
            PostsRoute(
                onNavigateToDetail = { navController.navigateOnce(PostDetailDestination(it)) },
                onNavigateToSettings = { navController.navigateOnce(SettingsDestination) },
            )
        }
        composable<PostDetailDestination> { entry ->
            PostDetailRoute(
                postId = entry.toRoute<PostDetailDestination>().postId,
                onNavigateBack = dropUnlessResumed { navController.popBackStack() },
            )
        }
        composable<SettingsDestination> {
            SettingsRoute(onNavigateBack = dropUnlessResumed { navController.popBackStack() })
        }
    }
}

/** Ignores the second tap of a double tap, which would open the same screen twice. */
private fun NavHostController.navigateOnce(destination: Any) {
    if (currentBackStackEntry?.lifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) == true) {
        navigate(destination)
    }
}
