package dev.kbzhu.presentation.food

import dev.kbzhu.domain.model.Food
import dev.kbzhu.domain.model.Nutrition
import dev.kbzhu.presentation.input.NutritionInputValues
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource

internal data class FoodFormState(val name: String = "", val nutrition: NutritionInputValues = NutritionInputValues(), val error: StringResource? = null)
internal data class FoodEditorState(val id: String, val form: FoodFormState)
internal data class FoodUiState(
    val date: LocalDate,
    val mode: FoodInputMode,
    val foods: List<Food> = emptyList(),
    val hasFoods: Boolean = false,
    val search: String = "",
    val selectedId: String? = null,
    val selected: Food? = null,
    val grams: String = "100",
    val preview: Nutrition? = null,
    val portionError: StringResource? = null,
    val newFood: FoodFormState = FoodFormState(),
    val editing: FoodEditorState? = null,
    val deleting: Food? = null,
    val busy: Boolean = false,
    val completed: Boolean = false,
)
