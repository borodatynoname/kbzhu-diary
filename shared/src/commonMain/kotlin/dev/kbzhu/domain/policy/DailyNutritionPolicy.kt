package dev.kbzhu.domain.policy

/** Mifflin–St Jeor coefficients and the agreed default daily macro distribution. */
internal object DailyNutritionPolicy {
    const val WEIGHT_KG_COEFFICIENT = 10.0
    const val HEIGHT_CM_COEFFICIENT = 6.25
    const val AGE_YEARS_COEFFICIENT = 5.0
    const val MALE_OFFSET = 5.0
    const val FEMALE_OFFSET = -161.0
    const val PROTEIN_ENERGY_SHARE = 0.20
    const val FAT_ENERGY_SHARE = 0.30
    const val CARBS_ENERGY_SHARE = 0.50
    const val PROTEIN_KCAL_PER_GRAM = 4.0
    const val FAT_KCAL_PER_GRAM = 9.0
    const val CARBS_KCAL_PER_GRAM = 4.0
}
