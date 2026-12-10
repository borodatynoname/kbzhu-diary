package dev.kbzhu.presentation.food

import dev.kbzhu.domain.model.Food
import dev.kbzhu.domain.model.Nutrition
import dev.kbzhu.domain.validation.FoodLimits
import dev.kbzhu.presentation.formatting.formatEditableNumber
import dev.kbzhu.presentation.input.NutritionField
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
    val grams: String = formatEditableNumber(FoodLimits.REFERENCE_MASS_GRAMS),
    val preview: Nutrition? = null,
    val portionError: StringResource? = null,
    val newFood: FoodFormState = FoodFormState(),
    val editing: FoodEditorState? = null,
    val deleting: Food? = null,
    val busy: Boolean = false,
    val completed: Boolean = false,
)

internal sealed interface FoodEvent {
    data class Mode(val value: FoodInputMode) : FoodEvent
    data class Search(val value: String) : FoodEvent
    data class Select(val id: String?) : FoodEvent
    data class Grams(val value: String) : FoodEvent
    data class Name(val value: String) : FoodEvent
    data class Nutrient(val field: NutritionField, val value: String) : FoodEvent
    data class Edit(val id: String) : FoodEvent
    data class EditName(val value: String) : FoodEvent
    data class EditNutrient(val field: NutritionField, val value: String) : FoodEvent
    data class Delete(val id: String) : FoodEvent
    data object SaveNew : FoodEvent
    data object AddEntry : FoodEvent
    data object SaveEdit : FoodEvent
    data object DismissEdit : FoodEvent
    data object ConfirmDelete : FoodEvent
    data object DismissDelete : FoodEvent
}
