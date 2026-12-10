package dev.kbzhu.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import dev.kbzhu.resources.*
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ValidationErrorText(message: StringResource?) {
    if (message != null) Text(stringResource(message), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
}

@Composable
internal fun DeleteConfirmationDialog(title: String, message: String, busy: Boolean, dismiss: () -> Unit, confirm: () -> Unit) {
    AlertDialog(onDismissRequest = { if (!busy) dismiss() }, title = { Text(title) }, text = { Text(message) },
        confirmButton = { TextButton(onClick = confirm, enabled = !busy) { Text(stringResource(Res.string.delete)) } },
        dismissButton = { TextButton(onClick = dismiss, enabled = !busy) { Text(stringResource(Res.string.cancel)) } })
}
