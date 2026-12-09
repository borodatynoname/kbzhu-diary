package dev.kbzhu.data.mapper

import dev.kbzhu.data.dto.UserProfileDto
import dev.kbzhu.domain.model.ActivityLevel
import dev.kbzhu.domain.model.Sex
import dev.kbzhu.domain.model.UserProfile
import dev.kbzhu.domain.model.WeightGoal

internal fun UserProfileDto.toDomain() = UserProfile(
    age = age,
    sex = when (sex) {
        "Male" -> Sex.Male
        "Female" -> Sex.Female
        else -> error("Unknown stored sex")
    },
    heightCm = heightCm,
    weightKg = weightKg,
    activity = when (activity) {
        "Sedentary" -> ActivityLevel.Sedentary
        "Light" -> ActivityLevel.Light
        "Moderate" -> ActivityLevel.Moderate
        "High" -> ActivityLevel.High
        "VeryHigh" -> ActivityLevel.VeryHigh
        else -> error("Unknown stored activity")
    },
    goal = when (goal) {
        "Lose" -> WeightGoal.Lose
        "Maintain" -> WeightGoal.Maintain
        "Gain" -> WeightGoal.Gain
        else -> error("Unknown stored goal")
    },
)

internal fun UserProfile.toDto() = UserProfileDto(
    age = age,
    sex = when (sex) { Sex.Male -> "Male"; Sex.Female -> "Female" },
    heightCm = heightCm,
    weightKg = weightKg,
    activity = when (activity) {
        ActivityLevel.Sedentary -> "Sedentary"
        ActivityLevel.Light -> "Light"
        ActivityLevel.Moderate -> "Moderate"
        ActivityLevel.High -> "High"
        ActivityLevel.VeryHigh -> "VeryHigh"
    },
    goal = when (goal) {
        WeightGoal.Lose -> "Lose"
        WeightGoal.Maintain -> "Maintain"
        WeightGoal.Gain -> "Gain"
    },
)
