package dev.kbzhu.domain.calculation

import dev.kbzhu.domain.model.Nutrition
import dev.kbzhu.domain.model.Sex
import dev.kbzhu.domain.model.UserProfile

/** Simplified Mifflin–St Jeor; see docs/ARCHITECTURE.md for sources and policy. */
fun estimateTarget(profile: UserProfile): Nutrition {
    val resting = 10 * profile.weightKg + 6.25 * profile.heightCm - 5 * profile.age +
        if (profile.sex == Sex.Male) 5 else -161
    val calories = resting * profile.activity.multiplier * profile.goal.multiplier
    return Nutrition(calories, calories * 0.20 / 4, calories * 0.30 / 9, calories * 0.50 / 4)
        .validateTarget()
}
