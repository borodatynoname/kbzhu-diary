package dev.kbzhu.domain.model

import dev.kbzhu.domain.validation.FoodLimits
import dev.kbzhu.domain.validation.PortionLimits
import dev.kbzhu.domain.validation.TargetLimits
import kotlinx.serialization.Serializable

/** Values are kcal and grams. Keep full precision until presentation. */
@Serializable
data class Nutrition(val calories: Double, val protein: Double, val fat: Double, val carbs: Double) {
    init {
        require(listOf(calories, protein, fat, carbs).all { it.isFinite() && it >= 0 })
    }

    operator fun plus(other: Nutrition) = Nutrition(
        calories + other.calories, protein + other.protein, fat + other.fat, carbs + other.carbs,
    )

    fun portion(grams: Double): Nutrition {
        require(grams.isFinite() && grams > 0 && grams <= PortionLimits.MAX_MASS_GRAMS)
        val scale = grams / FoodLimits.REFERENCE_MASS_GRAMS
        return Nutrition(calories * scale, protein * scale, fat * scale, carbs * scale)
    }

    fun validateFood(): Nutrition = apply {
        require(calories <= FoodLimits.MAX_CALORIES_PER_100G)
        require(protein + fat + carbs <= FoodLimits.MAX_TOTAL_MACROS_GRAMS + FoodLimits.TOTAL_MACROS_TOLERANCE_GRAMS)
    }

    fun validateTarget(): Nutrition = apply {
        require(calories in TargetLimits.MIN_CALORIES..TargetLimits.MAX_CALORIES)
        require(listOf(protein, fat, carbs).all { it <= TargetLimits.MAX_MACRO_GRAMS })
        require(protein + fat + carbs > 0)
    }

    companion object {
        val Zero = Nutrition(0.0, 0.0, 0.0, 0.0)
    }
}
