package dev.kbzhu.domain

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

@Serializable
enum class Sex { Male, Female }

@Serializable
enum class Activity(val multiplier: Double) {
    Sedentary(1.2), Light(1.375), Moderate(1.55), High(1.725), VeryHigh(1.9),
}

@Serializable
enum class Goal(val multiplier: Double) { Lose(0.85), Maintain(1.0), Gain(1.1) }

@Serializable
data class Profile(
    val age: Int,
    val sex: Sex,
    val heightCm: Double,
    val weightKg: Double,
    val activity: Activity,
    val goal: Goal,
) {
    init {
        require(age in 18..100)
        require(heightCm.isFinite() && heightCm in 100.0..250.0)
        require(weightKg.isFinite() && weightKg in 30.0..350.0)
    }
}

/** Simplified Mifflin–St Jeor; see docs/ARCHITECTURE.md for sources and policy. */
fun estimateTarget(profile: Profile): Nutrition {
    val resting = 10 * profile.weightKg + 6.25 * profile.heightCm - 5 * profile.age +
        if (profile.sex == Sex.Male) 5 else -161
    val calories = resting * profile.activity.multiplier * profile.goal.multiplier
    return Nutrition(calories, calories * 0.20 / 4, calories * 0.30 / 9, calories * 0.50 / 4)
        .validateTarget()
}

/** Decimal comma or dot; reject NaN, infinity, signs, grouping and exponents. */
fun parseDecimal(text: String): Double? {
    val trimmed = text.trim()
    if (!Regex("[0-9]+([.,][0-9]+)?").matches(trimmed)) return null
    return trimmed.replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }
}
