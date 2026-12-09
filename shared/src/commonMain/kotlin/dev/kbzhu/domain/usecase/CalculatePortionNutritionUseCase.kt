package dev.kbzhu.domain.usecase

import dev.kbzhu.domain.model.Nutrition

/** Pure calculation in grams, with no intermediate or display rounding. */
class CalculatePortionNutritionUseCase {
    operator fun invoke(per100g: Nutrition, grams: Double): Nutrition = per100g.portion(grams)
}
