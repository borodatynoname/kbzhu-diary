package dev.kbzhu.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.Saver
import dev.kbzhu.presentation.food.FoodInputMode
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.kbzhu.domain.usecase.CalculatePortionNutritionUseCase
import dev.kbzhu.domain.usecase.AddDiaryEntryUseCase
import dev.kbzhu.domain.usecase.SaveFoodUseCase
import dev.kbzhu.domain.usecase.DeleteFoodUseCase
import org.koin.core.scope.Scope
import org.koin.compose.koinInject
import dev.kbzhu.domain.model.DiarySnapshot
import dev.kbzhu.domain.model.Food
import dev.kbzhu.domain.model.Nutrition
import dev.kbzhu.domain.validation.FoodLimits
import dev.kbzhu.domain.validation.PortionLimits
import dev.kbzhu.presentation.formatting.formatCalories
import dev.kbzhu.presentation.formatting.formatEditableNumber
import dev.kbzhu.presentation.formatting.formatGrams
import dev.kbzhu.presentation.input.parseDecimalInput
import dev.kbzhu.resources.*
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun AddFoodScreen(data: DiarySnapshot, diaryScope: Scope, date: LocalDate, busy: Boolean, save: SaveAction, close: () -> Unit, added: () -> Unit) {
    val calculatePortion = koinInject<CalculatePortionNutritionUseCase>(scope = diaryScope)
    val addEntry = koinInject<AddDiaryEntryUseCase>(scope = diaryScope)
    val saveFood = koinInject<SaveFoodUseCase>(scope = diaryScope)
    val deleteFood = koinInject<DeleteFoodUseCase>(scope = diaryScope)
    var mode by rememberSaveable(stateSaver = foodModeSaver) {
        mutableStateOf(if (data.foods.isEmpty()) FoodInputMode.Create else FoodInputMode.Library)
    }
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var grams by rememberSaveable { mutableStateOf(formatEditableNumber(FoodLimits.REFERENCE_MASS_GRAMS)) }
    var search by rememberSaveable { mutableStateOf("") }
    var error by remember { mutableStateOf<StringResource?>(null) }
    var draft by rememberSaveable(stateSaver = FoodDraft.stateSaver) { mutableStateOf(FoodDraft()) }
    var editing by remember { mutableStateOf<Food?>(null) }
    var deleting by remember { mutableStateOf<Food?>(null) }
    val selected = data.foods.find { it.id == selectedId }
    val foods = data.foods.filter { it.name.contains(search.trim(),ignoreCase = true) }.sortedBy { it.name.lowercase() }
    val scroll = rememberLazyListState()
    LaunchedEffect(mode, selectedId) { scroll.scrollToItem(0) }
    LazyColumn(Modifier.fillMaxSize().imePadding(), state = scroll, contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                IconButton(onClick = close, enabled = !busy) { LineIcon(AppIcon.Back,stringResource(Res.string.close_add)) }
                ScreenHeading(stringResource(Res.string.add_food), dateLabel(date))
            }
        }
        item { SegmentedOptions(mode,FoodInputMode.entries,{ if (it == FoodInputMode.Library) stringResource(Res.string.my_foods) else stringResource(Res.string.new_food) },{ mode = it; selectedId = null; error = null },!busy) }
        if (mode == FoodInputMode.Create) {
            item {
                AppCard {
                    Text(stringResource(Res.string.new_food),style = MaterialTheme.typography.titleLarge)
                    Text(stringResource(Res.string.food_create_hint),color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FoodInputs(draft,!busy)
                    ErrorText(draft.error)
                    Button(onClick = {
                        draft.validated()?.let { (name,nutrition) ->
                            var savedFoodId: String? = null
                            save({ savedFoodId = saveFood(name = name,nutrition = nutrition).id }, {
                                selectedId = savedFoodId
                                grams = formatEditableNumber(FoodLimits.REFERENCE_MASS_GRAMS); draft = FoodDraft(); mode = FoodInputMode.Library
                            })
                        }
                    },enabled = !busy,modifier = Modifier.fillMaxWidth()) { Text(stringResource(Res.string.save_food)) }
                }
            }
        } else if (selected != null) {
            item {
                AppCard {
                    Row(verticalAlignment = Alignment.CenterVertically,horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        FoodEmblem()
                        Column(Modifier.weight(1f)) {
                            Text(selected.name,style = MaterialTheme.typography.titleLarge)
                            Text(stringResource(Res.string.food_calories_per_100g, formatCalories(selected.per100g.calories)),color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    TextButton(onClick = { selectedId = null; error = null },enabled = !busy) { Text(stringResource(Res.string.choose_other_food)) }
                    NumberField(grams,{ grams = it; error = null },stringResource(Res.string.portion_grams),!busy)
                    parseDecimalInput(grams)?.takeIf { it > 0 && it <= PortionLimits.MAX_MASS_GRAMS }?.let { NutritionPreview(calculatePortion(selected.per100g, it)) }
                    ErrorText(error)
                    Button(onClick = {
                        val amount = parseDecimalInput(grams)
                        if (amount == null || amount <= 0 || amount > PortionLimits.MAX_MASS_GRAMS) error = Res.string.error_portion
                        else save({ addEntry(selected.id,date,amount) },added)
                    },enabled = !busy,modifier = Modifier.fillMaxWidth()) { LineIcon(AppIcon.Plus); Spacer(Modifier.width(6.dp)); Text(stringResource(Res.string.add_to_diary)) }
                }
            }
        } else {
            item { FilledField(search,{ search = it },stringResource(Res.string.search_food),!busy) }
            if (foods.isEmpty()) item {
                AppCard {
                    Text(if (data.foods.isEmpty()) stringResource(Res.string.foods_empty) else stringResource(Res.string.search_empty),style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(Res.string.foods_reuse_hint),color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextButton(onClick = { mode = FoodInputMode.Create },enabled = !busy) { Text(stringResource(Res.string.create_food)) }
                }
            }
            items(foods,key = { it.id }) { food ->
                AppCard {
                    Row(Modifier.fillMaxWidth(),horizontalArrangement = Arrangement.spacedBy(12.dp),verticalAlignment = Alignment.CenterVertically) {
                        FoodEmblem()
                        Column(Modifier.weight(1f),verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(food.name,style = MaterialTheme.typography.titleMedium)
                            Text(stringResource(Res.string.calories_per_100g, formatCalories(food.per100g.calories)),color = MaterialTheme.colorScheme.onSurfaceVariant,style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(onClick = { selectedId = food.id; grams = formatEditableNumber(FoodLimits.REFERENCE_MASS_GRAMS) },enabled = !busy) { LineIcon(AppIcon.Plus,stringResource(Res.string.choose_food, food.name)) }
                    }
                    Text(stringResource(Res.string.macro_summary, formatGrams(food.per100g.protein), formatGrams(food.per100g.fat), formatGrams(food.per100g.carbs)),style = MaterialTheme.typography.bodySmall,color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row {
                        TextButton(onClick = { selectedId = food.id; grams = formatEditableNumber(FoodLimits.REFERENCE_MASS_GRAMS) },enabled = !busy) { Text(stringResource(Res.string.choose)) }
                        TextButton(onClick = { editing = food },enabled = !busy) { Text(stringResource(Res.string.edit)) }
                        TextButton(onClick = { deleting = food },enabled = !busy,colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant)) { Text(stringResource(Res.string.delete)) }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(20.dp)) }
    }
    editing?.let { food ->
        val editDraft = remember(food.id) { FoodDraft(food) }
        AlertDialog(onDismissRequest = { if (!busy) editing = null },title = { Text(stringResource(Res.string.edit_food)) },
            text = { Column(Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState()),verticalArrangement = Arrangement.spacedBy(12.dp)) { FoodInputs(editDraft,!busy); ErrorText(editDraft.error) } },
            confirmButton = { TextButton(onClick = {
                editDraft.validated()?.let { (name,nutrition) -> save({ saveFood(food.id,name,nutrition) },{ editing = null }) }
            },enabled = !busy) { Text(stringResource(Res.string.save)) } },
            dismissButton = { TextButton(onClick = { editing = null },enabled = !busy) { Text(stringResource(Res.string.cancel)) } })
    }
    deleting?.let { food ->
        ConfirmDelete(stringResource(Res.string.delete_food_title),stringResource(Res.string.delete_food_message, food.name),busy,
            { deleting = null },{ save({ deleteFood(food.id) },{ deleting = null }) })
    }
}

private val foodModeSaver = Saver<FoodInputMode, String>(
    save = { it.name }, restore = { name -> FoodInputMode.entries.firstOrNull { it.name == name } ?: FoodInputMode.Library },
)

private class FoodDraft(food: Food? = null) {
    companion object {
        val stateSaver = listSaver<FoodDraft, String>(
            save = { listOf(it.name, it.nutrition.calories, it.nutrition.protein, it.nutrition.fat, it.nutrition.carbs) },
            restore = { values -> FoodDraft().apply {
                name = values[0]
                nutrition.calories = values[1]; nutrition.protein = values[2]
                nutrition.fat = values[3]; nutrition.carbs = values[4]
            } },
        )
    }
    var name by mutableStateOf(food?.name.orEmpty())
    val nutrition = NutritionFields(food?.per100g)
    var error by mutableStateOf<StringResource?>(null)
    fun validated(): Pair<String,Nutrition>? {
        val parsed = nutrition.parse()
        error = when {
            name.trim().isEmpty() || name.trim().length > FoodLimits.MAX_NAME_LENGTH -> Res.string.error_food_name
            parsed == null || runCatching { parsed.validateFood() }.isFailure -> Res.string.error_food_nutrition
            else -> null
        }
        return if (error == null && parsed != null) name.trim() to parsed else null
    }
}

@Composable
private fun FoodInputs(draft: FoodDraft,enabled: Boolean) {
    FilledField(draft.name,{ draft.name = it; draft.error = null },stringResource(Res.string.food_name),enabled)
    Text(stringResource(Res.string.nutrition_per_100g),style = MaterialTheme.typography.labelLarge,color = MaterialTheme.colorScheme.onSurfaceVariant)
    NutritionInputs(draft.nutrition,enabled)
    Text(stringResource(Res.string.food_limits_hint),style = MaterialTheme.typography.bodySmall,color = MaterialTheme.colorScheme.onSurfaceVariant)
}
