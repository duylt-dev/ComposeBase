package pion.tech.composebase.core.designsystem.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import pion.tech.composebase.core.util.ClickGuard

/**
 * Wraps [onClick] so that rapid taps run it once. For components without an App* version.
 *
 * Each component guards only itself. Buttons meant to be tapped fast (+/-, keypad) pass `isRepeatable = true`.
 */
@Composable
fun rememberSingleClick(onClick: () -> Unit): () -> Unit {
    val currentOnClick by rememberUpdatedState(onClick)
    val guard = remember { ClickGuard() }
    return remember { { if (guard.tryClick()) currentOnClick() } }
}

/** `Modifier.clickable` that ignores rapid taps. */
@Composable
fun Modifier.singleClickable(
    enabled: Boolean = true,
    onClickLabel: String? = null,
    role: Role? = null,
    onClick: () -> Unit,
): Modifier = clickable(
    enabled = enabled,
    onClickLabel = onClickLabel,
    role = role,
    onClick = rememberSingleClick(onClick),
)

@Composable
fun AppButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isRepeatable: Boolean = false,
    content: @Composable RowScope.() -> Unit,
) {
    Button(
        onClick = if (isRepeatable) onClick else rememberSingleClick(onClick),
        modifier = modifier,
        enabled = enabled,
        content = content,
    )
}

/** The second choice next to an [AppButton]. */
@Composable
fun AppOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    OutlinedButton(
        onClick = rememberSingleClick(onClick),
        modifier = modifier,
        enabled = enabled,
        content = content,
    )
}

/** A link or a dialog button. */
@Composable
fun AppTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    TextButton(onClick = rememberSingleClick(onClick), modifier = modifier, enabled = enabled) { Text(text) }
}

@Composable
fun AppIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isRepeatable: Boolean = false,
    content: @Composable () -> Unit,
) {
    IconButton(
        onClick = if (isRepeatable) onClick else rememberSingleClick(onClick),
        modifier = modifier,
        enabled = enabled,
        content = content,
    )
}

@Composable
fun AppCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        onClick = rememberSingleClick(onClick),
        modifier = modifier,
        enabled = enabled,
        content = content,
    )
}
