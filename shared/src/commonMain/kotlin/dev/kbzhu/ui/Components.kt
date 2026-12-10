package dev.kbzhu.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import dev.kbzhu.ui.theme.*
import dev.kbzhu.resources.*
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun NumberField(value: String, onChange: (String) -> Unit, label: String, enabled: Boolean = true, modifier: Modifier = Modifier) {
    FilledField(value, onChange, label, enabled, modifier, KeyboardType.Decimal)
}

@Composable
internal fun FilledField(value: String, onChange: (String) -> Unit, label: String, enabled: Boolean = true, modifier: Modifier = Modifier, keyboardType: KeyboardType = KeyboardType.Text) {
    TextField(value, onChange, label = { Text(label) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType), enabled = enabled,
        modifier = modifier.fillMaxWidth(), shape = InputFieldTokens.Shape,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent,
        ))
}

@Composable
internal fun AppCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(modifier.fillMaxWidth(), shape = AppCardTokens.Shape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(AppCardTokens.BorderWidth, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = AppCardTokens.Elevation)) {
        Column(Modifier.padding(AppCardTokens.ContentPadding), verticalArrangement = Arrangement.spacedBy(AppCardTokens.ContentSpacing), content = content)
    }
}

@Composable
internal fun ScreenHeading(title: String, subtitle: String? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(ScreenHeadingTokens.SubtitleSpacing)) {
        Text(title, style = MaterialTheme.typography.headlineMedium)
        if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
internal fun <T> SegmentedOptions(value: T, values: List<T>, text: @Composable (T) -> String, onChange: (T) -> Unit, enabled: Boolean = true) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerHighest, shape = SegmentedChoiceTokens.ContainerShape) {
        Row(Modifier.fillMaxWidth().padding(SegmentedChoiceTokens.ContainerPadding), horizontalArrangement = Arrangement.spacedBy(SegmentedChoiceTokens.OptionSpacing)) {
            values.forEach { option ->
                val selected = option == value
                TextButton(onClick = { onChange(option) }, enabled = enabled, modifier = Modifier.weight(1f).heightIn(min = SegmentedChoiceTokens.MinimumOptionHeight).semantics { this.selected = selected; role = Role.RadioButton },
                    shape = SegmentedChoiceTokens.OptionShape, contentPadding = SegmentedChoiceTokens.OptionPadding,
                    colors = ButtonDefaults.textButtonColors(
                        containerColor = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )) { Text(text(option), style = MaterialTheme.typography.labelLarge) }
            }
        }
    }
}

@Composable
internal fun <T> Choice(label: String, value: T, values: List<T>, text: @Composable (T) -> String, onChange: (T) -> Unit, enabled: Boolean = true) {
    var expanded by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(DropdownChoiceTokens.LabelSpacing)) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Box {
            OutlinedButton(onClick = { expanded = true }, enabled = enabled, modifier = Modifier.fillMaxWidth(),
                shape = DropdownChoiceTokens.Shape, contentPadding = DropdownChoiceTokens.ContentPadding) {
                Text(text(value), modifier = Modifier.weight(1f))
                LineIcon(AppIcon.Next)
            }
            DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
                values.forEach { option -> DropdownMenuItem(text = { Text(text(option)) }, onClick = { onChange(option); expanded = false }) }
            }
        }
    }
}

@Composable
internal fun ErrorText(message: StringResource?) {
    if (message != null) Text(stringResource(message), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
}

@Composable
internal fun ConfirmDelete(title: String, message: String, busy: Boolean, dismiss: () -> Unit, confirm: () -> Unit) {
    AlertDialog(onDismissRequest = { if (!busy) dismiss() }, title = { Text(title) }, text = { Text(message) },
        confirmButton = { TextButton(onClick = confirm, enabled = !busy) { Text(stringResource(Res.string.delete)) } },
        dismissButton = { TextButton(onClick = dismiss, enabled = !busy) { Text(stringResource(Res.string.cancel)) } })
}
