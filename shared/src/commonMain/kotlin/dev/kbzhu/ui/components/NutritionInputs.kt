package dev.kbzhu.ui.components

import androidx.compose.runtime.Composable
import dev.kbzhu.presentation.input.NutritionField
import dev.kbzhu.presentation.input.NutritionInputValues
import dev.kbzhu.resources.*
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun NutritionInputs(values: NutritionInputValues, change: (NutritionField, String) -> Unit, enabled: Boolean) {
    DecimalInputField(values.calories, { change(NutritionField.Calories, it) }, stringResource(Res.string.calories_input), enabled)
    DecimalInputField(values.protein, { change(NutritionField.Protein, it) }, stringResource(Res.string.protein_input), enabled)
    DecimalInputField(values.fat, { change(NutritionField.Fat, it) }, stringResource(Res.string.fat_input), enabled)
    DecimalInputField(values.carbs, { change(NutritionField.Carbs, it) }, stringResource(Res.string.carbs_input), enabled)
}
