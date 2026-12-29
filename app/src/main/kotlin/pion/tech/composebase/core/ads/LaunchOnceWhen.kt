package pion.tech.composebase.core.ads

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.first

/** Runs [action] the first time [condition] is true, and never again while this stays in the composition. */
@Composable
internal fun LaunchOnceWhen(condition: Boolean, action: () -> Unit) {
    val currentCondition by rememberUpdatedState(condition)
    val currentAction by rememberUpdatedState(action)
    LaunchedEffect(Unit) {
        snapshotFlow { currentCondition }.first { it }
        currentAction()
    }
}
