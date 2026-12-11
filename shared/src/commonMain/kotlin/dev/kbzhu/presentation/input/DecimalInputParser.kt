package dev.kbzhu.presentation.input

private val decimalPattern = Regex("[0-9]+([.,][0-9]+)?")

/** Decimal comma or dot; reject NaN, infinity, signs, grouping and exponents. */
internal fun parseDecimalInput(text: String): Double? {
    val trimmed = text.trim()
    if (!decimalPattern.matches(trimmed)) return null
    return trimmed.replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }
}
