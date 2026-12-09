package dev.kbzhu.domain

/** Decimal comma or dot; reject NaN, infinity, signs, grouping and exponents. */
fun parseDecimal(text: String): Double? {
    val trimmed = text.trim()
    if (!Regex("[0-9]+([.,][0-9]+)?").matches(trimmed)) return null
    return trimmed.replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }
}
