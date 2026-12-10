package dev.kbzhu.ui

import androidx.compose.runtime.Composable
import dev.kbzhu.presentation.input.NutritionField
import dev.kbzhu.presentation.input.NutritionInputValues
import dev.kbzhu.resources.*
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun NutritionInputs(values: NutritionInputValues, change: (NutritionField, String) -> Unit, enabled: Boolean) {
    NumberField(values.calories, { change(NutritionField.Calories, it) }, stringResource(Res.string.calories_input), enabled)
    NumberField(values.protein, { change(NutritionField.Protein, it) }, stringResource(Res.string.protein_input), enabled)
    NumberField(values.fat, { change(NutritionField.Fat, it) }, stringResource(Res.string.fat_input), enabled)
    NumberField(values.carbs, { change(NutritionField.Carbs, it) }, stringResource(Res.string.carbs_input), enabled)
}
