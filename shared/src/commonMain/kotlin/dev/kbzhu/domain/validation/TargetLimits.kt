package dev.kbzhu.domain.validation

/** Manual calories and macros are independent; at least one macro must be positive. */
object TargetLimits {
    const val MIN_CALORIES = 800.0
    const val MAX_CALORIES = 10000.0
    const val MAX_MACRO_GRAMS = 1500.0
}
