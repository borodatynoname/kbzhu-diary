package dev.kbzhu.presentation.formatting

import kotlin.math.round

private const val DISPLAY_GRAMS_SCALE = 10.0

// Display rounding must not be used when restoring editable values or performing calculations.
internal fun formatGrams(value: Double): String {
    val rounded = round(value * DISPLAY_GRAMS_SCALE) / DISPLAY_GRAMS_SCALE
    return rounded.toString().removeSuffix(".0").replace('.', ',')
}

internal fun formatEditableNumber(value: Double): String {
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

internal fun formatCalories(value: Double): String = round(value).toLong().toString()
