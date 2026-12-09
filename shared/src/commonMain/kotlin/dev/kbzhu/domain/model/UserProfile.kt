package dev.kbzhu.domain.model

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
        require(age in 18..100)
        require(heightCm.isFinite() && heightCm in 100.0..250.0)
        require(weightKg.isFinite() && weightKg in 30.0..350.0)
    }
}
