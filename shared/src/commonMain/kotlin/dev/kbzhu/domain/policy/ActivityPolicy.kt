package dev.kbzhu.domain.policy

/** Existing activity heuristics used by the daily target estimate. */
internal object ActivityPolicy {
    const val SEDENTARY_MULTIPLIER = 1.2
    const val LIGHT_MULTIPLIER = 1.375
    const val MODERATE_MULTIPLIER = 1.55
    const val HIGH_MULTIPLIER = 1.725
    const val VERY_HIGH_MULTIPLIER = 1.9
}
