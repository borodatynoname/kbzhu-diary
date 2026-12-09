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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.kbzhu.data.*
import dev.kbzhu.domain.Nutrition
import dev.kbzhu.domain.parseDecimal
import kotlinx.datetime.LocalDate

@Composable
internal fun AddFoodScreen(data: DiaryData, repo: DiaryRepository, date: LocalDate, busy: Boolean, save: SaveAction, close: () -> Unit, added: () -> Unit) {
    var mode by rememberSaveable { mutableIntStateOf(if (data.foods.isEmpty()) 1 else 0) }
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var grams by rememberSaveable { mutableStateOf("100") }
    var search by rememberSaveable { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var draft by remember { mutableStateOf(FoodDraft()) }
    var editing by remember { mutableStateOf<Food?>(null) }
    var deleting by remember { mutableStateOf<Food?>(null) }
    val selected = data.foods.find { it.id == selectedId }
    val foods = data.foods.filter { it.name.contains(search.trim(),ignoreCase = true) }.sortedBy { it.name.lowercase() }
    val scroll = rememberLazyListState()
    LaunchedEffect(mode, selectedId) { scroll.scrollToItem(0) }
    LazyColumn(Modifier.fillMaxSize().imePadding(), state = scroll, contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                IconButton(onClick = close, enabled = !busy) { LineIcon(AppIcon.Back,"Закрыть добавление") }
                ScreenHeading("Добавить еду", dateLabel(date))
            }
        }
        item { SegmentedOptions(mode,listOf(0,1),{ if (it == 0) "Мои продукты" else "Новый продукт" },{ mode = it; selectedId = null; error = null },!busy) }
        if (mode == 1) {
            item {
                AppCard {
                    Text("Новый продукт",style = MaterialTheme.typography.titleLarge)
                    Text("Внесите данные с упаковки на 100 г. Затем укажите массу своей порции.",color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FoodInputs(draft,!busy)
                    ErrorText(draft.error)
                    Button(onClick = {
                        draft.validated()?.let { (name,nutrition) ->
                            val previousIds = data.foods.map { it.id }.toSet()
                            save({ repo.saveFood(name = name,nutrition = nutrition) }, {
                                selectedId = repo.data.value.foods.firstOrNull { it.id !in previousIds }?.id
                                grams = "100"; draft = FoodDraft(); mode = 0
                            })
                        }
                    },enabled = !busy,modifier = Modifier.fillMaxWidth()) { Text("Сохранить продукт") }
                }
            }
        } else if (selected != null) {
            item {
                AppCard {
                    Row(verticalAlignment = Alignment.CenterVertically,horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        FoodEmblem()
                        Column(Modifier.weight(1f)) {
                            Text(selected.name,style = MaterialTheme.typography.titleLarge)
                            Text("На 100 г: ${energy(selected.per100g.calories)} ккал",color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    TextButton(onClick = { selectedId = null; error = null },enabled = !busy) { Text("Выбрать другой продукт") }
                    NumberField(grams,{ grams = it; error = null },"Масса порции, г",!busy)
                    parseDecimal(grams)?.takeIf { it > 0 && it <= 5000 }?.let { NutritionPreview(selected.per100g.portion(it)) }
                    ErrorText(error)
                    Button(onClick = {
                        val amount = parseDecimal(grams)
                        if (amount == null || amount <= 0 || amount > 5000) error = "Укажите массу больше 0 и не больше 5000 г."
                        else save({ repo.addEntry(selected.id,date,amount) },added)
                    },enabled = !busy,modifier = Modifier.fillMaxWidth()) { LineIcon(AppIcon.Plus); Spacer(Modifier.width(6.dp)); Text("Добавить в дневник") }
                }
            }
        } else {
            item { FilledField(search,{ search = it },"Найти продукт",!busy) }
            if (foods.isEmpty()) item {
                AppCard {
                    Text(if (data.foods.isEmpty()) "Здесь будут ваши продукты" else "Ничего не найдено",style = MaterialTheme.typography.titleMedium)
                    Text("Создайте продукт один раз и используйте его в дневнике снова.",color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextButton(onClick = { mode = 1 },enabled = !busy) { Text("Создать продукт") }
                }
            }
            items(foods,key = { it.id }) { food ->
                AppCard {
                    Row(Modifier.fillMaxWidth(),horizontalArrangement = Arrangement.spacedBy(12.dp),verticalAlignment = Alignment.CenterVertically) {
                        FoodEmblem()
                        Column(Modifier.weight(1f),verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(food.name,style = MaterialTheme.typography.titleMedium)
                            Text("${energy(food.per100g.calories)} ккал на 100 г",color = MaterialTheme.colorScheme.onSurfaceVariant,style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(onClick = { selectedId = food.id; grams = "100" },enabled = !busy) { LineIcon(AppIcon.Plus,"Выбрать ${food.name}") }
                    }
                    Text("Б ${number(food.per100g.protein)} · Ж ${number(food.per100g.fat)} · У ${number(food.per100g.carbs)} г",style = MaterialTheme.typography.bodySmall,color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row {
                        TextButton(onClick = { selectedId = food.id; grams = "100" },enabled = !busy) { Text("Выбрать") }
                        TextButton(onClick = { editing = food },enabled = !busy) { Text("Изменить") }
                        TextButton(onClick = { deleting = food },enabled = !busy,colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant)) { Text("Удалить") }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(20.dp)) }
    }
    editing?.let { food ->
        val editDraft = remember(food.id) { FoodDraft(food) }
        AlertDialog(onDismissRequest = { if (!busy) editing = null },title = { Text("Изменить продукт") },
            text = { Column(Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState()),verticalArrangement = Arrangement.spacedBy(12.dp)) { FoodInputs(editDraft,!busy); ErrorText(editDraft.error) } },
            confirmButton = { TextButton(onClick = {
                editDraft.validated()?.let { (name,nutrition) -> save({ repo.saveFood(food.id,name,nutrition) },{ editing = null }) }
            },enabled = !busy) { Text("Сохранить") } },
            dismissButton = { TextButton(onClick = { editing = null },enabled = !busy) { Text("Отмена") } })
    }
    deleting?.let { food ->
        ConfirmDelete("Удалить продукт?","${food.name} исчезнет из списка. Уже добавленные записи дневника сохранятся.",busy,
            { deleting = null },{ save({ repo.deleteFood(food.id) },{ deleting = null }) })
    }
}

private class FoodDraft(food: Food? = null) {
    var name by mutableStateOf(food?.name.orEmpty())
    val nutrition = NutritionFields(food?.per100g)
    var error by mutableStateOf<String?>(null)
    fun validated(): Pair<String,Nutrition>? {
        val parsed = nutrition.parse()
        error = when {
            name.trim().isEmpty() || name.trim().length > 80 -> "Название должно содержать от 1 до 80 символов."
            parsed == null || runCatching { parsed.validateFood() }.isFailure -> "Проверьте КБЖУ: нужны четыре неотрицательных числа в указанных пределах."
            else -> null
        }
        return if (error == null && parsed != null) name.trim() to parsed else null
    }
}

@Composable
private fun FoodInputs(draft: FoodDraft,enabled: Boolean) {
    FilledField(draft.name,{ draft.name = it; draft.error = null },"Название продукта",enabled)
    Text("Пищевая ценность на 100 г",style = MaterialTheme.typography.labelLarge,color = MaterialTheme.colorScheme.onSurfaceVariant)
    NutritionInputs(draft.nutrition,enabled)
    Text("Калории: 0–1000. Белки, жиры и углеводы: в сумме до 100 г. Можно вводить дробные числа с запятой.",style = MaterialTheme.typography.bodySmall,color = MaterialTheme.colorScheme.onSurfaceVariant)
}
