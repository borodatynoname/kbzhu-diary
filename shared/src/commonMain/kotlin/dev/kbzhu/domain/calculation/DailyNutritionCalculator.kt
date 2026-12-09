package dev.kbzhu.domain.calculation

import dev.kbzhu.domain.model.Nutrition
import dev.kbzhu.domain.model.Sex
import dev.kbzhu.domain.model.UserProfile
import dev.kbzhu.domain.policy.DailyNutritionPolicy

/** Simplified Mifflin–St Jeor; see docs/ARCHITECTURE.md for sources and policy. */
fun estimateTarget(profile: UserProfile): Nutrition {
    val resting = DailyNutritionPolicy.WEIGHT_KG_COEFFICIENT * profile.weightKg +
        DailyNutritionPolicy.HEIGHT_CM_COEFFICIENT * profile.heightCm -
        DailyNutritionPolicy.AGE_YEARS_COEFFICIENT * profile.age +
        if (profile.sex == Sex.Male) DailyNutritionPolicy.MALE_OFFSET else DailyNutritionPolicy.FEMALE_OFFSET
    val calories = resting * profile.activity.multiplier * profile.goal.multiplier
    return Nutrition(
        calories = calories,
        protein = calories * DailyNutritionPolicy.PROTEIN_ENERGY_SHARE / DailyNutritionPolicy.PROTEIN_KCAL_PER_GRAM,
        fat = calories * DailyNutritionPolicy.FAT_ENERGY_SHARE / DailyNutritionPolicy.FAT_KCAL_PER_GRAM,
        carbs = calories * DailyNutritionPolicy.CARBS_ENERGY_SHARE / DailyNutritionPolicy.CARBS_KCAL_PER_GRAM,
    ).validateTarget()
}
