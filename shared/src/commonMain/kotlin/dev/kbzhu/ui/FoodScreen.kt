package dev.kbzhu.ui

import dev.kbzhu.ui.components.*

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import dev.kbzhu.ui.theme.ScreenLayoutTokens
import androidx.compose.ui.unit.dp
import dev.kbzhu.presentation.food.*
import dev.kbzhu.presentation.input.NutritionField
import dev.kbzhu.presentation.formatting.formatCalories
import dev.kbzhu.presentation.formatting.formatGrams
import dev.kbzhu.resources.*
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun FoodScreen(state: FoodUiState, onEvent: (FoodEvent) -> Unit, close: () -> Unit) {
    val mode = state.mode
    val selected = state.selected
    val busy = state.busy || state.completed
    val date = state.date
    val foods = state.foods
    val draft = state.newFood
    val scroll = rememberLazyListState()
    LaunchedEffect(mode, state.selectedId) { scroll.scrollToItem(0) }
    LazyColumn(Modifier.fillMaxSize().imePadding(), state = scroll, contentPadding = PaddingValues(ScreenLayoutTokens.ContentPadding), verticalArrangement = Arrangement.spacedBy(ScreenLayoutTokens.SectionSpacing)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(FoodLayoutTokens.HeaderSpacing)) {
                IconButton(onClick = close, enabled = !busy) { LineIcon(AppIcon.Back,stringResource(Res.string.close_add)) }
                ScreenHeading(stringResource(Res.string.add_food), dateLabel(date))
            }
        }
        item { SegmentedChoice(mode,FoodInputMode.entries,{ if (it == FoodInputMode.Library) stringResource(Res.string.my_foods) else stringResource(Res.string.new_food) },{ onEvent(FoodEvent.ChangeInputMode(it)) },!busy) }
        if (mode == FoodInputMode.Create) {
            item {
                AppCard {
                    Text(stringResource(Res.string.new_food),style = MaterialTheme.typography.titleLarge)
                    Text(stringResource(Res.string.food_create_hint),color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FoodInputs(draft,{ onEvent(FoodEvent.ChangeNewFoodName(it)) },{ field, value -> onEvent(FoodEvent.ChangeNewFoodNutrient(field, value)) },!busy)
                    ValidationErrorText(draft.error)
                    Button(onClick = { onEvent(FoodEvent.SaveNewFood) },enabled = !busy,modifier = Modifier.fillMaxWidth()) { Text(stringResource(Res.string.save_food)) }
                }
            }
        } else if (selected != null) {
            item {
                AppCard {
                    Row(verticalAlignment = Alignment.CenterVertically,horizontalArrangement = Arrangement.spacedBy(ScreenLayoutTokens.RowSpacing)) {
                        FoodPlaceholderIcon()
                        Column(Modifier.weight(1f)) {
                            Text(selected.name,style = MaterialTheme.typography.titleLarge)
                            Text(stringResource(Res.string.food_calories_per_100g, formatCalories(selected.per100g.calories)),color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    TextButton(onClick = { onEvent(FoodEvent.SelectFood(null)) },enabled = !busy) { Text(stringResource(Res.string.choose_other_food)) }
                    DecimalInputField(state.grams,{ onEvent(FoodEvent.ChangePortionGrams(it)) },stringResource(Res.string.portion_grams),!busy)
                    state.preview?.let { NutritionPreviewCard(it) }
                    ValidationErrorText(state.portionError)
                    Button(onClick = { onEvent(FoodEvent.AddDiaryEntry) },enabled = !busy,modifier = Modifier.fillMaxWidth()) { LineIcon(AppIcon.Plus); Spacer(Modifier.width(ScreenLayoutTokens.ActionIconSpacing)); Text(stringResource(Res.string.add_to_diary)) }
                }
            }
        } else {
            item { AppTextField(state.search,{ onEvent(FoodEvent.ChangeSearchQuery(it)) },stringResource(Res.string.search_food),!busy) }
            if (foods.isEmpty()) item {
                AppCard {
                    Text(if (!state.hasFoods) stringResource(Res.string.foods_empty) else stringResource(Res.string.search_empty),style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(Res.string.foods_reuse_hint),color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextButton(onClick = { onEvent(FoodEvent.ChangeInputMode(FoodInputMode.Create)) },enabled = !busy) { Text(stringResource(Res.string.create_food)) }
                }
            }
            items(foods,key = { it.id }) { food ->
                AppCard {
                    Row(Modifier.fillMaxWidth(),horizontalArrangement = Arrangement.spacedBy(ScreenLayoutTokens.RowSpacing),verticalAlignment = Alignment.CenterVertically) {
                        FoodPlaceholderIcon()
                        Column(Modifier.weight(1f),verticalArrangement = Arrangement.spacedBy(FoodLayoutTokens.DescriptionSpacing)) {
                            Text(food.name,style = MaterialTheme.typography.titleMedium)
                            Text(stringResource(Res.string.calories_per_100g, formatCalories(food.per100g.calories)),color = MaterialTheme.colorScheme.onSurfaceVariant,style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(onClick = { onEvent(FoodEvent.SelectFood(food.id)) },enabled = !busy) { LineIcon(AppIcon.Plus,stringResource(Res.string.choose_food, food.name)) }
                    }
                    Text(stringResource(Res.string.macro_summary, formatGrams(food.per100g.protein), formatGrams(food.per100g.fat), formatGrams(food.per100g.carbs)),style = MaterialTheme.typography.bodySmall,color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row {
                        TextButton(onClick = { onEvent(FoodEvent.SelectFood(food.id)) },enabled = !busy) { Text(stringResource(Res.string.choose)) }
                        TextButton(onClick = { onEvent(FoodEvent.EditFood(food.id)) },enabled = !busy) { Text(stringResource(Res.string.edit)) }
                        TextButton(onClick = { onEvent(FoodEvent.RequestFoodDeletion(food.id)) },enabled = !busy,colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant)) { Text(stringResource(Res.string.delete)) }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(ScreenLayoutTokens.ContentPadding)) }
    }
    state.editing?.let { editor ->
        AlertDialog(onDismissRequest = { if (!busy) onEvent(FoodEvent.DismissFoodEditor) },title = { Text(stringResource(Res.string.edit_food)) },
            text = { Column(Modifier.heightIn(max = FoodLayoutTokens.EditorMaximumHeight).verticalScroll(rememberScrollState()),verticalArrangement = Arrangement.spacedBy(ScreenLayoutTokens.RowSpacing)) {
                FoodInputs(editor.form,{ onEvent(FoodEvent.ChangeEditedFoodName(it)) },{ field, value -> onEvent(FoodEvent.ChangeEditedFoodNutrient(field, value)) },!busy)
                ValidationErrorText(editor.form.error)
            } },
            confirmButton = { TextButton(onClick = { onEvent(FoodEvent.SaveEditedFood) },enabled = !busy) { Text(stringResource(Res.string.save)) } },
            dismissButton = { TextButton(onClick = { onEvent(FoodEvent.DismissFoodEditor) },enabled = !busy) { Text(stringResource(Res.string.cancel)) } })
    }
    state.deleting?.let { food ->
        DeleteConfirmationDialog(stringResource(Res.string.delete_food_title),stringResource(Res.string.delete_food_message, food.name),busy,
            { onEvent(FoodEvent.DismissFoodDeletion) },{ onEvent(FoodEvent.ConfirmFoodDeletion) })
    }
}

@Composable
private fun FoodInputs(form: FoodFormState, changeName: (String) -> Unit, changeNutrition: (NutritionField, String) -> Unit, enabled: Boolean) {
    AppTextField(form.name,changeName,stringResource(Res.string.food_name),enabled)
    Text(stringResource(Res.string.nutrition_per_100g),style = MaterialTheme.typography.labelLarge,color = MaterialTheme.colorScheme.onSurfaceVariant)
    NutritionInputs(form.nutrition,changeNutrition,enabled)
    Text(stringResource(Res.string.food_limits_hint),style = MaterialTheme.typography.bodySmall,color = MaterialTheme.colorScheme.onSurfaceVariant)
}

private object FoodLayoutTokens {
    val HeaderSpacing = 10.dp
    val DescriptionSpacing = 3.dp
    val EditorMaximumHeight = 440.dp
}
