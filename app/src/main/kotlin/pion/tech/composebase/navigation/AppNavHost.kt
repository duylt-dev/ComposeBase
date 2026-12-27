package pion.tech.composebase.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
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
            SettingsRoute(onNavigateBack = { navController.navigateBackFrom(entry) })
        }
    }
}
