package dev.kbzhu.data.dto

import kotlinx.serialization.Serializable

internal const val DIARY_SCHEMA_VERSION = 1

/** Version-one wire format. Names and defaults must remain compatible with existing files. */
@Serializable
internal data class DiaryDocumentDto(
    val schemaVersion: Int = DIARY_SCHEMA_VERSION,
    val profile: UserProfileDto? = null,
    val manualTarget: NutritionDto? = null,
    val foods: List<FoodDto> = emptyList(),
    val entries: List<DiaryEntryDto> = emptyList(),
)

@Serializable
internal data class NutritionDto(val calories: Double, val protein: Double, val fat: Double, val carbs: Double)

@Serializable
internal data class UserProfileDto(
    val age: Int,
    val sex: String,
    val heightCm: Double,
    val weightKg: Double,
    val activity: String,
    val goal: String,
)

@Serializable
internal data class FoodDto(val id: String, val name: String, val per100g: NutritionDto)

@Serializable
internal data class DiaryEntryDto(
    val id: String,
    val date: String,
    val foodName: String,
    val per100g: NutritionDto,
    val grams: Double,
)
