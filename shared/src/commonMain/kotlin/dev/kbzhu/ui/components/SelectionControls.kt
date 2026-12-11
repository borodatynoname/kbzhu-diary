package dev.kbzhu.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import dev.kbzhu.ui.theme.DropdownChoiceTokens
import dev.kbzhu.ui.theme.SegmentedChoiceTokens

@Composable
internal fun <T> SegmentedChoice(value: T, values: List<T>, text: @Composable (T) -> String, onChange: (T) -> Unit, enabled: Boolean = true) {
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
internal fun <T> DropdownChoiceField(label: String, value: T, values: List<T>, text: @Composable (T) -> String, onChange: (T) -> Unit, enabled: Boolean = true) {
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
