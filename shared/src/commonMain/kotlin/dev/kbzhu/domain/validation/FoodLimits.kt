package dev.kbzhu.domain.validation

/** Label nutrition is entered per reference mass; total macros allow floating-point tolerance. */
object FoodLimits {
    const val REFERENCE_MASS_GRAMS = 100.0
    const val MAX_NAME_LENGTH = 80
    const val MAX_CALORIES_PER_100G = 1000.0
    const val MAX_TOTAL_MACROS_GRAMS = 100.0
    const val TOTAL_MACROS_TOLERANCE_GRAMS = 0.000001
}
