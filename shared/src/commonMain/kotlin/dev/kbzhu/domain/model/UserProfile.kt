package dev.kbzhu.domain.model

import dev.kbzhu.domain.validation.ProfileLimits
import kotlinx.serialization.Serializable

@Serializable
data class UserProfile(
    val age: Int,
    val sex: Sex,
    val heightCm: Double,
    val weightKg: Double,
    val activity: ActivityLevel,
    val goal: WeightGoal,
) {
    init {
        require(age in ProfileLimits.MIN_AGE_YEARS..ProfileLimits.MAX_AGE_YEARS)
        require(heightCm.isFinite() && heightCm in ProfileLimits.MIN_HEIGHT_CM..ProfileLimits.MAX_HEIGHT_CM)
        require(weightKg.isFinite() && weightKg in ProfileLimits.MIN_WEIGHT_KG..ProfileLimits.MAX_WEIGHT_KG)
    }
}
