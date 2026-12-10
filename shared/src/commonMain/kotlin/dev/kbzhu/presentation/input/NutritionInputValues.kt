package dev.kbzhu.presentation.input

import dev.kbzhu.domain.model.Nutrition
import dev.kbzhu.presentation.formatting.*

internal enum class NutritionField { Calories, Protein, Fat, Carbs }
internal data class NutritionInputValues(val calories: String = "", val protein: String = "", val fat: String = "", val carbs: String = "") {
    fun changed(field: NutritionField, value: String): NutritionInputValues = when (field) {
        NutritionField.Calories -> copy(calories = value)
        NutritionField.Protein -> copy(protein = value)
        NutritionField.Fat -> copy(fat = value)
        NutritionField.Carbs -> copy(carbs = value)
    }
    fun parse(): Nutrition? {
        val values = listOf(calories, protein, fat, carbs).map { parseDecimalInput(it) ?: return null }
        return Nutrition(values[0], values[1], values[2], values[3])
    }
    companion object {
        fun from(nutrition: Nutrition?, editable: Boolean = true): NutritionInputValues = nutrition?.let {
            if (editable) NutritionInputValues(formatEditableNumber(it.calories), formatEditableNumber(it.protein), formatEditableNumber(it.fat), formatEditableNumber(it.carbs))
            else NutritionInputValues(formatCalories(it.calories), formatGrams(it.protein), formatGrams(it.fat), formatGrams(it.carbs))
        } ?: NutritionInputValues()
    }
}
