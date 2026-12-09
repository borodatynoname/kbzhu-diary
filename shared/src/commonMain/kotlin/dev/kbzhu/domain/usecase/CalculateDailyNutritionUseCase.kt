package dev.kbzhu.domain.usecase

import dev.kbzhu.domain.calculation.estimateTarget
import dev.kbzhu.domain.model.Nutrition
import dev.kbzhu.domain.model.UserProfile

/** Pure preview calculation; invalid/out-of-range targets retain the calculator's validation contract. */
class CalculateDailyNutritionUseCase {
    operator fun invoke(profile: UserProfile): Nutrition = estimateTarget(profile)
}
