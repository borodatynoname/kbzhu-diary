package dev.kbzhu.domain.policy

/** Existing loss/maintenance/gain heuristics; no silent target clamping. */
internal object WeightGoalPolicy {
    const val LOSS_MULTIPLIER = 0.85
    const val MAINTENANCE_MULTIPLIER = 1.0
    const val GAIN_MULTIPLIER = 1.1
}
