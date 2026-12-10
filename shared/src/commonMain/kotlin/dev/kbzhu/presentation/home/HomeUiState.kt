package dev.kbzhu.presentation.home

import dev.kbzhu.domain.model.DiaryEntry
import dev.kbzhu.domain.model.Nutrition
import kotlinx.datetime.LocalDate

internal data class NutritionProgress(
    val caloriesFraction: Float = 0f,
    val caloriesPercent: Int? = null,
    val proteinFraction: Float = 0f,
    val fatFraction: Float = 0f,
    val carbsFraction: Float = 0f,
)

internal data class HomeUiState(
    val today: LocalDate,
    val total: Nutrition = Nutrition.Zero,
    val target: Nutrition? = null,
    val entries: List<DiaryEntry> = emptyList(),
    val recentEntries: List<DiaryEntry> = emptyList(),
    val progress: NutritionProgress = NutritionProgress(),
)
