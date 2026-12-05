package dev.kbzhu.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import dev.kbzhu.domain.Nutrition
import dev.kbzhu.domain.parseDecimal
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
internal fun nutritionText(value: Nutrition) = "${energy(value.calories)} ккал · Б ${number(value.protein)} · Ж ${number(value.fat)} · У ${number(value.carbs)} г"

@Composable
internal fun NumberField(value: String, onChange: (String) -> Unit, label: String, enabled: Boolean = true) {
    OutlinedTextField(value, onChange, label = { Text(label) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), enabled = enabled,
        modifier = Modifier.fillMaxWidth())
}

@Composable
internal fun <T> Choice(label: String, value: T, values: List<T>, text: (T) -> String, onChange: (T) -> Unit, enabled: Boolean = true) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
            Text("$label: ${text(value)}")
        }
        DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
            values.forEach { option ->
                DropdownMenuItem(text = { Text(text(option)) }, onClick = { onChange(option); expanded = false })
            }
        }
    }
}

@Composable
internal fun ErrorText(message: String?) {
    if (message != null) Text(message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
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
    NumberField(fields.calories, { fields.calories = it }, "Калории, ккал", enabled)
    NumberField(fields.protein, { fields.protein = it }, "Белки, г", enabled)
    NumberField(fields.fat, { fields.fat = it }, "Жиры, г", enabled)
    NumberField(fields.carbs, { fields.carbs = it }, "Углеводы, г", enabled)
}

@Composable
internal fun ConfirmDelete(title: String, message: String, busy: Boolean, dismiss: () -> Unit, confirm: () -> Unit) {
    AlertDialog(onDismissRequest = { if (!busy) dismiss() }, title = { Text(title) }, text = { Text(message) },
        confirmButton = { TextButton(onClick = confirm, enabled = !busy) { Text("Удалить") } },
        dismissButton = { TextButton(onClick = dismiss, enabled = !busy) { Text("Отмена") } })
}
