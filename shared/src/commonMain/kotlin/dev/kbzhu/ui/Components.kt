package dev.kbzhu.ui

import dev.kbzhu.domain.model.Nutrition
import dev.kbzhu.domain.parseDecimal

import dev.kbzhu.resources.*
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlin.math.round

internal fun number(value: Double): String = (round(value * 10) / 10).toString().removeSuffix(".0").replace('.', ',')
internal fun editableNumber(value: Double): String {
    val raw = value.toString()
    if (!raw.contains('E', ignoreCase = true)) return raw.removeSuffix(".0").replace('.', ',')
    val parts = raw.uppercase().split('E')
    val whole = parts[0].substringBefore('.')
    val digits = parts[0].replace(".", "")
    val point = whole.length + parts[1].toInt()
    val expanded = when {
        point <= 0 -> "0." + "0".repeat(-point) + digits
        point >= digits.length -> digits + "0".repeat(point - digits.length)
        else -> digits.substring(0, point) + "." + digits.substring(point)
    }
    return (if ('.' in expanded) expanded.trimEnd('0').trimEnd('.') else expanded).replace('.', ',')
}
internal fun energy(value: Double): String = round(value).toLong().toString()

@Composable
internal fun NumberField(value: String, onChange: (String) -> Unit, label: String, enabled: Boolean = true, modifier: Modifier = Modifier) {
    FilledField(value, onChange, label, enabled, modifier, KeyboardType.Decimal)
}

@Composable
internal fun FilledField(value: String, onChange: (String) -> Unit, label: String, enabled: Boolean = true, modifier: Modifier = Modifier, keyboardType: KeyboardType = KeyboardType.Text) {
    TextField(value, onChange, label = { Text(label) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType), enabled = enabled,
        modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp),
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
    Card(modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp), content = content)
    }
}

@Composable
internal fun ScreenHeading(title: String, subtitle: String? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(title, style = MaterialTheme.typography.headlineMedium)
        if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
internal fun <T> SegmentedOptions(value: T, values: List<T>, text: @Composable (T) -> String, onChange: (T) -> Unit, enabled: Boolean = true) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerHighest, shape = RoundedCornerShape(16.dp)) {
        Row(Modifier.fillMaxWidth().padding(4.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            values.forEach { option ->
                val selected = option == value
                TextButton(onClick = { onChange(option) }, enabled = enabled, modifier = Modifier.weight(1f).heightIn(min = 44.dp).semantics { this.selected = selected; role = Role.RadioButton },
                    shape = RoundedCornerShape(12.dp), contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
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
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Box {
            OutlinedButton(onClick = { expanded = true }, enabled = enabled, modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp), contentPadding = PaddingValues(14.dp)) {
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

internal class NutritionFields(initial: Nutrition?) {
    var calories by mutableStateOf(initial?.calories?.let(::editableNumber).orEmpty())
    var protein by mutableStateOf(initial?.protein?.let(::editableNumber).orEmpty())
    var fat by mutableStateOf(initial?.fat?.let(::editableNumber).orEmpty())
    var carbs by mutableStateOf(initial?.carbs?.let(::editableNumber).orEmpty())
    fun parse(): Nutrition? {
        val values = listOf(calories, protein, fat, carbs).map { parseDecimal(it) ?: return null }
        return Nutrition(values[0], values[1], values[2], values[3])
    }
}

@Composable
internal fun NutritionInputs(fields: NutritionFields, enabled: Boolean) {
    NumberField(fields.calories, { fields.calories = it }, stringResource(Res.string.calories_input), enabled)
    NumberField(fields.protein, { fields.protein = it }, stringResource(Res.string.protein_input), enabled)
    NumberField(fields.fat, { fields.fat = it }, stringResource(Res.string.fat_input), enabled)
    NumberField(fields.carbs, { fields.carbs = it }, stringResource(Res.string.carbs_input), enabled)
}

@Composable
internal fun ConfirmDelete(title: String, message: String, busy: Boolean, dismiss: () -> Unit, confirm: () -> Unit) {
    AlertDialog(onDismissRequest = { if (!busy) dismiss() }, title = { Text(title) }, text = { Text(message) },
        confirmButton = { TextButton(onClick = confirm, enabled = !busy) { Text(stringResource(Res.string.delete)) } },
        dismissButton = { TextButton(onClick = dismiss, enabled = !busy) { Text(stringResource(Res.string.cancel)) } })
}
