package ge.yet.game.uikit.components.dialog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties

/**
 * The Pressed Paper dialog: xl 28 corners, a serif title and text buttons.
 *
 * @param destructive draws [confirmLabel] in Crimson. Use a verb ("Delete"), never "OK".
 * @param inProgress replaces the confirm verb with a spinner, disables Cancel and
 *   blocks dismissal until the work ends.
 * @param errorMessage replaces [text] when the action failed.
 */
@Composable
fun PaperDialog(
    title: String,
    text: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    dismissLabel: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    destructive: Boolean = false,
    inProgress: Boolean = false,
    errorMessage: String? = null,
) {
    val scheme = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = { if (!inProgress) onDismiss() },
        modifier = modifier,
        properties = DialogProperties(dismissOnBackPress = !inProgress, dismissOnClickOutside = !inProgress),
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = scheme.surface,
        titleContentColor = scheme.onSurface,
        textContentColor = if (errorMessage != null) scheme.error else scheme.onSurfaceVariant,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = { Text(errorMessage ?: text, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                enabled = !inProgress,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = if (destructive) scheme.error else scheme.primary,
                    disabledContentColor = if (destructive) scheme.error else scheme.primary,
                ),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (inProgress) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = if (destructive) scheme.error else scheme.primary,
                            strokeWidth = 2.dp,
                        )
                    }
                    Text(confirmLabel, style = MaterialTheme.typography.labelLarge)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !inProgress,
                colors = ButtonDefaults.textButtonColors(contentColor = scheme.onSurface),
            ) {
                Text(dismissLabel, style = MaterialTheme.typography.labelLarge)
            }
        },
    )
}
