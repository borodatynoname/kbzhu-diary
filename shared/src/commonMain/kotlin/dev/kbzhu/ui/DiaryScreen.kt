package dev.kbzhu.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.kbzhu.data.*
import dev.kbzhu.domain.Nutrition
import dev.kbzhu.domain.parseDecimal
import kotlinx.datetime.*
import kotlin.time.Instant

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DiaryScreen(
    data: DiaryData, repo: DiaryRepository, date: LocalDate, today: LocalDate,
    selectDate: (LocalDate) -> Unit, openFoods: () -> Unit, openProfile: () -> Unit,
    busy: Boolean, save: SaveAction,
) {
    var datePicker by remember { mutableStateOf(false) }
    var adding by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<DiaryEntry?>(null) }
    var deleting by remember { mutableStateOf<DiaryEntry?>(null) }
    val entries = data.entriesOn(date)
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("Дневник питания", style = MaterialTheme.typography.headlineMedium) }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = { selectDate(date.minus(1, DateTimeUnit.DAY)) }, enabled = !busy) { Text("Назад") }
                TextButton(onClick = { datePicker = true }, enabled = !busy) {
                    Text(if (date == today) "Сегодня" else "${date.day.toString().padStart(2, '0')}.${date.month.number.toString().padStart(2, '0')}.${date.year}")
                }
                TextButton(onClick = { selectDate(date.plus(1, DateTimeUnit.DAY)) }, enabled = date < today && !busy) { Text("Вперёд") }
            }
        }
        item { SummaryCard(data.totalsOn(date), data.target, openProfile) }
        item {
            Button(onClick = { if (data.foods.isEmpty()) openFoods() else adding = true }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                Text(if (data.foods.isEmpty()) "Создать первый продукт" else "Добавить еду")
            }
        }
        if (entries.isEmpty()) item {
            Text("Здесь пока нет записей", style = MaterialTheme.typography.titleMedium)
            Text("Выберите продукт и укажите массу порции. Итоги дня появятся автоматически.")
        }
        items(entries, key = { it.id }) { entry ->
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(entry.foodName, style = MaterialTheme.typography.titleMedium)
                    Text("${number(entry.grams)} г · ${nutritionText(entry.nutrition)}")
                    Row {
                        TextButton(onClick = { editing = entry }, enabled = !busy) { Text("Изменить порцию") }
                        TextButton(onClick = { deleting = entry }, enabled = !busy) { Text("Удалить") }
                    }
                }
            }
        }
        item { Text("Нормы ориентировочные. Они не заменяют индивидуальные рекомендации специалиста.", style = MaterialTheme.typography.bodySmall) }
    }
    if (datePicker) {
        val state = remember(date, today) { DatePickerState(
            locale = russianCalendarLocale(),
            initialSelectedDateMillis = date.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) =
                    Instant.fromEpochMilliseconds(utcTimeMillis).toLocalDateTime(TimeZone.UTC).date <= today
            },
        ) }
        DatePickerDialog(onDismissRequest = { datePicker = false },
            confirmButton = { TextButton(onClick = {
                state.selectedDateMillis?.let { selectDate(Instant.fromEpochMilliseconds(it).toLocalDateTime(TimeZone.UTC).date) }
                datePicker = false
            }) { Text("Выбрать") } },
            dismissButton = { TextButton(onClick = { datePicker = false }) { Text("Отмена") } }) {
            DatePicker(state = state, showModeToggle = false, title = { Text("Выберите день", Modifier.padding(24.dp)) })
        }
    }
    if (adding) EntryDialog(data.foods, null, busy, { adding = false }) { foodId, grams ->
        save({ repo.addEntry(foodId, date, grams) }, { adding = false })
    }
    editing?.let { entry ->
        EntryDialog(emptyList(), entry, busy, { editing = null }) { _, grams ->
            save({ repo.updatePortion(entry.id, grams) }, { editing = null })
        }
    }
    deleting?.let { entry ->
        ConfirmDelete("Удалить запись?", "${entry.foodName}, ${number(entry.grams)} г. Итоги дня будут пересчитаны.", busy,
            { deleting = null }, { save({ repo.deleteEntry(entry.id) }, { deleting = null }) })
    }
}

@Composable
private fun SummaryCard(total: Nutrition, target: Nutrition?, openProfile: () -> Unit) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("${energy(total.calories)} ккал", style = MaterialTheme.typography.headlineLarge)
            if (target == null) {
                Text(nutritionText(total))
                Text("Задайте суточные цели, чтобы видеть прогресс.")
                TextButton(onClick = openProfile) { Text("Настроить цели") }
            } else {
                Text("из ${energy(target.calories)} ккал · " + if (total.calories <= target.calories)
                    "осталось ${energy(target.calories - total.calories)}" else "выше цели на ${energy(total.calories - target.calories)}")
                LinearProgressIndicator(progress = { (total.calories / target.calories).toFloat().coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                MacroProgress("Белки", total.protein, target.protein)
                MacroProgress("Жиры", total.fat, target.fat)
                MacroProgress("Углеводы", total.carbs, target.carbs)
            }
        }
    }
}

@Composable
private fun MacroProgress(label: String, current: Double, goal: Double) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("$label: ${number(current)} / ${number(goal)} г")
        if (goal > 0) LinearProgressIndicator(progress = { (current / goal).toFloat().coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun EntryDialog(foods: List<Food>, entry: DiaryEntry?, busy: Boolean, dismiss: () -> Unit, confirm: (String, Double) -> Unit) {
    var selected by remember { mutableStateOf(foods.firstOrNull()) }
    var grams by remember { mutableStateOf(entry?.grams?.let(::editableNumber) ?: "100") }
    var error by remember { mutableStateOf<String?>(null) }
    val nutrition = entry?.per100g ?: selected?.per100g
    AlertDialog(onDismissRequest = { if (!busy) dismiss() },
        title = { Text(if (entry == null) "Добавить еду" else "Изменить порцию") },
        text = {
            Column(Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (entry == null && selected != null) Choice("Продукт", selected!!, foods, { it.name }, { selected = it }, !busy)
                else Text(entry?.foodName.orEmpty())
                NumberField(grams, { grams = it; error = null }, "Масса порции, г", !busy)
                val amount = parseDecimal(grams)?.takeIf { it > 0 && it <= 5000 }
                if (amount != null && nutrition != null) Text(nutritionText(nutrition.portion(amount)))
                ErrorText(error)
            }
        },
        confirmButton = { TextButton(onClick = {
            val amount = parseDecimal(grams)
            if (amount == null || amount <= 0 || amount > 5000) error = "Укажите массу больше 0 и не больше 5000 г."
            else confirm(selected?.id.orEmpty(), amount)
        }, enabled = !busy) { Text("Сохранить") } },
        dismissButton = { TextButton(onClick = dismiss, enabled = !busy) { Text("Отмена") } })
}
