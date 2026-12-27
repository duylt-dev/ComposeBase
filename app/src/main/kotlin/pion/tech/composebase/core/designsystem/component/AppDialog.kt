package pion.tech.composebase.core.designsystem.component

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** One button when [dismissText] is null, two otherwise. Back and a tap outside call [onDismiss]. */
@Composable
fun AppDialog(
    title: String,
    text: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    dismissText: String? = null,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = { AppTextButton(text = confirmText, onClick = onConfirm) },
        dismissButton = dismissText?.let { { AppTextButton(text = it, onClick = onDismiss) } },
    )
}
