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
    data class ChangeInputMode(val value: FoodInputMode) : FoodEvent
    data class ChangeSearchQuery(val value: String) : FoodEvent
    data class SelectFood(val id: String?) : FoodEvent
    data class ChangePortionGrams(val value: String) : FoodEvent
    data class ChangeNewFoodName(val value: String) : FoodEvent
    data class ChangeNewFoodNutrient(val field: NutritionField, val value: String) : FoodEvent
    data class EditFood(val id: String) : FoodEvent
    data class ChangeEditedFoodName(val value: String) : FoodEvent
    data class ChangeEditedFoodNutrient(val field: NutritionField, val value: String) : FoodEvent
    data class RequestFoodDeletion(val id: String) : FoodEvent
    data object SaveNewFood : FoodEvent
    data object AddDiaryEntry : FoodEvent
    data object SaveEditedFood : FoodEvent
    data object DismissFoodEditor : FoodEvent
    data object ConfirmFoodDeletion : FoodEvent
    data object DismissFoodDeletion : FoodEvent
}
