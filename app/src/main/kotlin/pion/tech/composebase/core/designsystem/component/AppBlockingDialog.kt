package pion.tech.composebase.core.designsystem.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/** A dialog that only its own buttons close: Back and a tap outside do nothing. */
@Composable
fun AppBlockingDialog(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
    ) {
        Surface(modifier = modifier, shape = MaterialTheme.shapes.extraLarge) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, content = content)
        }
    }
}
