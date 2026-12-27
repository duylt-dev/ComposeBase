package pion.tech.composebase.navigation

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import kotlinx.serialization.Serializable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class NavigationActionsTest {
    @Serializable
    private data object Home

    @Serializable
    private data class Detail(val id: Int)

    @Serializable
    private data object Tab

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private lateinit var controller: NavHostController

    private val current: NavBackStackEntry get() = controller.currentBackStackEntry!!
    private val previousRoute: String? get() = controller.previousBackStackEntry?.destination?.route

    @Before
    fun setUp() {
        compose.setContent {
            controller = rememberNavController()
            NavHost(controller, startDestination = Home) {
                composable<Home> {}
                composable<Detail> {}
                composable<Tab> {}
            }
        }
        compose.waitForIdle()
    }

    @Test
    fun navigateFrom_spam_opensOneScreen() {
        compose.runOnIdle {
            val home = current
            repeat(5) { controller.navigateFrom(home, Detail(it)) }

            assertEquals(0, current.toRoute<Detail>().id)
            assertEquals(home.id, controller.previousBackStackEntry?.id)
        }
    }

    @Test
    fun navigateFrom_worksBeforeTheScreenIsResumed() {
        compose.activityRule.scenario.moveToState(Lifecycle.State.STARTED)
        compose.activityRule.scenario.onActivity { controller.navigateFrom(current, Detail(1)) }
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)

        compose.runOnIdle { assertEquals(1, current.toRoute<Detail>().id) }
    }

    @Test
    fun navigateBackFrom_spam_closesOneScreen() {
        compose.runOnIdle { controller.navigateFrom(current, Detail(1)) }
        compose.runOnIdle { controller.navigateFrom(current, Detail(2)) }
        compose.runOnIdle {
            val top = current
            repeat(5) { controller.navigateBackFrom(top) }

            assertEquals(1, current.toRoute<Detail>().id)
        }
    }

    @Test
    fun navigateBackFrom_keepsTheFirstScreen() {
        compose.runOnIdle {
            val home = current
            controller.navigateBackFrom(home)

            assertEquals(home.id, current.id)
        }
    }

    @Test
    fun replaceFrom_removesTheCallingScreen() {
        compose.runOnIdle { controller.navigateFrom(current, Detail(1)) }
        compose.runOnIdle {
            val home = controller.previousBackStackEntry
            val detail = current
            repeat(5) { controller.replaceFrom(detail, Tab) }

            assertEquals(home?.id, controller.previousBackStackEntry?.id)
        }
    }

    @Test
    fun resetTo_leavesOneScreen() {
        compose.runOnIdle { controller.navigateFrom(current, Detail(1)) }
        compose.runOnIdle {
            controller.resetTo(Tab)
            val tab = current
            controller.resetTo(Tab)

            assertEquals(tab.id, current.id)
            assertNull(previousRoute)
        }
    }

    @Test
    fun switchTab_spam_keepsOneCopyOfEachTab() {
        compose.runOnIdle {
            val home = current
            repeat(5) {
                controller.switchTab(Tab)
                controller.switchTab(Home)
            }
            assertEquals(home.id, current.id)
            assertNull(previousRoute)

            controller.switchTab(Tab)
            assertEquals(home.id, controller.previousBackStackEntry?.id)
        }
    }
}
