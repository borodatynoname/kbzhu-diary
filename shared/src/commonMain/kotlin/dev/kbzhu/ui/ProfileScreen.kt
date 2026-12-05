package dev.kbzhu.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.kbzhu.data.*
import dev.kbzhu.domain.*

@Composable
internal fun ProfileScreen(data: DiaryData, repo: DiaryRepository, busy: Boolean, save: SaveAction) {
    val profile = data.profile
    var age by remember(profile) { mutableStateOf(profile?.age?.toString().orEmpty()) }
    var height by remember(profile) { mutableStateOf(profile?.heightCm?.let(::editableNumber).orEmpty()) }
    var weight by remember(profile) { mutableStateOf(profile?.weightKg?.let(::editableNumber).orEmpty()) }
    var sex by remember(profile) { mutableStateOf(profile?.sex ?: Sex.Female) }
    var activity by remember(profile) { mutableStateOf(profile?.activity ?: Activity.Sedentary) }
    var goal by remember(profile) { mutableStateOf(profile?.goal ?: Goal.Maintain) }
    var manual by remember(data.manualTarget) { mutableStateOf(data.manualTarget != null) }
    val fields = remember(data.manualTarget, profile) {
        NutritionFields(data.target).also { inputs ->
            // Derived estimates are display values; preserve all digits of an existing manual goal.
            if (data.manualTarget == null) data.target?.let { estimate ->
                inputs.calories = energy(estimate.calories)
                inputs.protein = number(estimate.protein)
                inputs.fat = number(estimate.fat)
                inputs.carbs = number(estimate.carbs)
            }
        }
    }
    var error by remember { mutableStateOf<String?>(null) }
    var saved by remember { mutableStateOf(false) }
    val parsedProfile = runCatching {
        Profile(age.trim().toInt(), sex, parseDecimal(height) ?: error("height"),
            parseDecimal(weight) ?: error("weight"), activity, goal)
    }.getOrNull()
    val estimate = parsedProfile?.let { runCatching { estimateTarget(it) }.getOrNull() }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Профиль и цели", style = MaterialTheme.typography.headlineMedium)
        Text("Рассчитайте ориентировочные нормы или задайте собственные значения.")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Text("Задать КБЖУ вручную", modifier = Modifier.weight(1f))
            Switch(manual, { manual = it; error = null; saved = false }, enabled = !busy)
        }
        if (manual) {
            Text("Суточные цели", style = MaterialTheme.typography.titleLarge)
            NutritionInputs(fields, !busy)
            Text("800–10000 ккал; каждый макронутриент — 0–1500 г. Хотя бы один должен быть больше нуля. Калории и БЖУ задаются независимо.", style = MaterialTheme.typography.bodySmall)
        } else {
            NumberField(age, { age = it; saved = false }, "Возраст, лет (18–100)", !busy)
            Choice("Пол для формулы", sex, Sex.entries, { if (it == Sex.Male) "Мужской" else "Женский" }, { sex = it; saved = false }, !busy)
            NumberField(height, { height = it; saved = false }, "Рост, см (100–250)", !busy)
            NumberField(weight, { weight = it; saved = false }, "Вес, кг (30–350)", !busy)
            Choice("Активность", activity, Activity.entries, ::activityName, { activity = it; saved = false }, !busy)
            Choice("Цель", goal, Goal.entries, { when (it) {
                Goal.Lose -> "Похудение"
                Goal.Maintain -> "Поддержание"
                Goal.Gain -> "Набор массы"
            } }, { goal = it; saved = false }, !busy)
            if (estimate != null) Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Ваша расчётная норма", style = MaterialTheme.typography.titleMedium)
                    Text(nutritionText(estimate))
                }
            }
        }
        ErrorText(error)
        if (saved) Text("Цели сохранены", color = MaterialTheme.colorScheme.primary)
        Button(onClick = {
            saved = false
            val target = if (manual) fields.parse()?.let { runCatching { it.validateTarget() }.getOrNull() } else null
            when {
                manual && target == null -> error = "Проверьте четыре значения КБЖУ и указанные пределы."
                !manual && parsedProfile == null -> error = "Проверьте возраст, рост и вес. Возраст укажите целым числом."
                !manual && estimate == null -> error = "Расчёт выходит за рабочие пределы. Проверьте профиль или задайте цели вручную."
                else -> {
                    error = null
                    save({ repo.saveGoals(if (manual) data.profile else parsedProfile, target) }, { saved = true })
                }
            }
        }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Сохранить цели") }
        Text("Расчёт для взрослых от 18 лет по формуле Миффлина — Сан Жеора. Нормы ориентировочные и не заменяют рекомендации специалиста.", style = MaterialTheme.typography.bodySmall)
        HorizontalDivider()
        Text("Данные на устройстве", style = MaterialTheme.typography.titleMedium)
        Text("Профиль и дневник сохраняются локально. Аккаунт и интернет не нужны. Удаление приложения может удалить записи. Системная резервная копия iOS может включать данные приложения.", style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(12.dp))
    }
}

private fun activityName(activity: Activity): String = when (activity) {
    Activity.Sedentary -> "Минимальная · мало движения"
    Activity.Light -> "Лёгкая · занятия 1–3 раза в неделю"
    Activity.Moderate -> "Средняя · занятия 3–5 раз в неделю"
    Activity.High -> "Высокая · занятия 6–7 раз в неделю"
    Activity.VeryHigh -> "Очень высокая · тяжёлые нагрузки"
}
