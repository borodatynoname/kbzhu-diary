package dev.kbzhu.data.mapper

import dev.kbzhu.data.dto.NutritionDto
import dev.kbzhu.domain.model.Nutrition

internal fun NutritionDto.toDomain() = Nutrition(calories, protein, fat, carbs)
internal fun Nutrition.toDto() = NutritionDto(calories, protein, fat, carbs)
