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

@Composable
internal fun FoodsScreen(data: DiaryData, repo: DiaryRepository, busy: Boolean, save: SaveAction) {
    var dialog by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Food?>(null) }
    var deleting by remember { mutableStateOf<Food?>(null) }
    var search by remember { mutableStateOf("") }
    val foods = data.foods.filter { it.name.contains(search.trim(), ignoreCase = true) }.sortedBy { it.name.lowercase() }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("Мои продукты", style = MaterialTheme.typography.headlineMedium) }
        item { Text("Внесите данные с упаковки на 100 г. Продукты можно использовать много раз.") }
        item { Button(onClick = { editing = null; dialog = true }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Новый продукт") } }
        if (data.foods.isNotEmpty()) item {
            OutlinedTextField(search, { search = it }, label = { Text("Найти продукт") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        }
        if (foods.isEmpty()) item { Text(if (data.foods.isEmpty()) "Ваш список пока пуст" else "Ничего не найдено") }
        items(foods, key = { it.id }) { food ->
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(food.name, style = MaterialTheme.typography.titleMedium)
                    Text("На 100 г: ${nutritionText(food.per100g)}")
                    Row {
                        TextButton(onClick = { editing = food; dialog = true }, enabled = !busy) { Text("Изменить") }
                        TextButton(onClick = { deleting = food }, enabled = !busy) { Text("Удалить") }
                    }
                }
            }
        }
    }
    if (dialog) FoodDialog(editing, busy, { dialog = false }) { name, nutrition ->
        save({ repo.saveFood(editing?.id, name, nutrition) }, { dialog = false })
    }
    deleting?.let { food ->
        ConfirmDelete("Удалить продукт?", "${food.name} исчезнет из списка. Уже добавленные записи дневника сохранятся.", busy,
            { deleting = null }, { save({ repo.deleteFood(food.id) }, { deleting = null }) })
    }
}

@Composable
private fun FoodDialog(food: Food?, busy: Boolean, dismiss: () -> Unit, confirm: (String, Nutrition) -> Unit) {
    var name by remember { mutableStateOf(food?.name.orEmpty()) }
    val fields = remember { NutritionFields(food?.per100g) }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(onDismissRequest = { if (!busy) dismiss() }, title = { Text(if (food == null) "Новый продукт" else "Изменить продукт") },
        text = {
            Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Название") }, singleLine = true, enabled = !busy, modifier = Modifier.fillMaxWidth())
                Text("Пищевая ценность на 100 г")
                NutritionInputs(fields, !busy)
                Text("Калории: 0–1000. Белки, жиры и углеводы: в сумме до 100 г. Допустима запятая.", style = MaterialTheme.typography.bodySmall)
                ErrorText(error)
            }
        },
        confirmButton = { TextButton(onClick = {
            val parsed = fields.parse()
            when {
                name.trim().isEmpty() || name.trim().length > 80 -> error = "Название должно содержать от 1 до 80 символов."
                parsed == null || runCatching { parsed.validateFood() }.isFailure -> error = "Проверьте КБЖУ: нужны четыре неотрицательных числа в указанных пределах."
                else -> confirm(name.trim(), parsed)
            }
        }, enabled = !busy) { Text("Сохранить") } },
        dismissButton = { TextButton(onClick = dismiss, enabled = !busy) { Text("Отмена") } })
}
