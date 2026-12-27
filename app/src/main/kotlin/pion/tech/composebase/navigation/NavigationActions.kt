package pion.tech.composebase.navigation

import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController

/**
 * Opens [destination] on top of [from].
 *
 * AppNavHost uses the functions of this file instead of `navigate()` and `popBackStack()`.
 */
fun NavHostController.navigateFrom(from: NavBackStackEntry, destination: Any) {
    if (isOnTop(from)) navigate(destination)
}

/** Opens [destination] in place of [from]: Back skips [from]. */
fun NavHostController.replaceFrom(from: NavBackStackEntry, destination: Any) {
    if (!isOnTop(from)) return
    navigate(destination) {
        popUpTo(from.destination.id) { inclusive = true }
    }
}

/** Closes [from]. Never closes the first screen, which would leave the app blank. */
fun NavHostController.navigateBackFrom(from: NavBackStackEntry) {
    if (isOnTop(from) && previousBackStackEntry != null) popBackStack()
}

/** Closes every screen and opens [destination]: after login, onboarding or logout. */
fun NavHostController.resetTo(destination: Any) {
    if (currentDestination?.hasRoute(destination::class) == true) return
    navigate(destination) {
        popUpTo(graph.id) { inclusive = true }
    }
}

/** Switches bottom tab. Each tab exists once and keeps its state. */
fun NavHostController.switchTab(destination: Any) {
    navigate(destination) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/**
 * False once the asking screen is no longer on top: its request is then a repeated tap.
 *
 * Do not check for RESUMED instead: a screen returning from the background receives its waiting
 * effects while only STARTED, and the navigation would be lost.
 */
private fun NavHostController.isOnTop(entry: NavBackStackEntry): Boolean =
    currentBackStackEntry?.id == entry.id
