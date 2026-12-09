package dev.kbzhu.domain.model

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
        require(grams.isFinite() && grams > 0 && grams <= 5000)
        val scale = grams / 100.0
        return Nutrition(calories * scale, protein * scale, fat * scale, carbs * scale)
    }

    fun validateFood(): Nutrition = apply {
        require(calories <= 1000 && protein + fat + carbs <= 100.000001)
    }

    fun validateTarget(): Nutrition = apply {
        require(calories in 800.0..10000.0)
        require(listOf(protein, fat, carbs).all { it <= 1500 })
        require(protein + fat + carbs > 0)
    }

    companion object {
        val Zero = Nutrition(0.0, 0.0, 0.0, 0.0)
    }
}
