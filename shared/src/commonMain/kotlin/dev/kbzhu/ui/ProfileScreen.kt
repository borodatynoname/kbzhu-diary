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
    Column(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(20.dp),verticalArrangement = Arrangement.spacedBy(18.dp)) {
        ScreenHeading("Профиль", "Ваши данные и суточные цели")
        AppCard {
            Row(Modifier.fillMaxWidth(),verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f),verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Свои цели КБЖУ",style = MaterialTheme.typography.titleMedium)
                    Text("Вместо автоматического расчёта",style = MaterialTheme.typography.bodySmall,color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(manual,{ manual = it; error = null; saved = false },enabled = !busy)
            }
        }
        if (manual) {
            AppCard {
                Text("Суточные цели",style = MaterialTheme.typography.titleLarge)
                NutritionInputs(fields,!busy)
                Text("800–10000 ккал; каждый макронутриент — 0–1500 г. Хотя бы один должен быть больше нуля. Калории и БЖУ задаются независимо.",style = MaterialTheme.typography.bodySmall,color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            AppCard {
                Text("Ваши данные",style = MaterialTheme.typography.titleLarge)
                Text("Пол для формулы",style = MaterialTheme.typography.labelLarge,color = MaterialTheme.colorScheme.onSurfaceVariant)
                SegmentedOptions(sex,Sex.entries,{ if (it == Sex.Male) "Мужской" else "Женский" },{ sex = it; saved = false },!busy)
                NumberField(age,{ age = it; saved = false },"Возраст, лет (18–100)",!busy)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    NumberField(height,{ height = it; saved = false },"Рост, см",!busy,Modifier.weight(1f))
                    NumberField(weight,{ weight = it; saved = false },"Вес, кг",!busy,Modifier.weight(1f))
                }
                Text("Рост: 100–250 см · Вес: 30–350 кг",style = MaterialTheme.typography.bodySmall,color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            AppCard {
                Text("Активность и цель",style = MaterialTheme.typography.titleLarge)
                Choice("Уровень активности",activity,Activity.entries,::activityName,{ activity = it; saved = false },!busy)
                Text("Цель по весу",style = MaterialTheme.typography.labelLarge,color = MaterialTheme.colorScheme.onSurfaceVariant)
                SegmentedOptions(goal,Goal.entries,{ when (it) {
                    Goal.Lose -> "Снизить"
                    Goal.Maintain -> "Сохранить"
                    Goal.Gain -> "Набрать"
                } },{ goal = it; saved = false },!busy)
            }
            estimate?.let { NutritionPreview(it,"Расчётная суточная норма") }
        }
        ErrorText(error)
        if (saved) Text("Цели сохранены",color = MaterialTheme.colorScheme.primary)
        Button(onClick = {
            saved = false
            val target = if (manual) fields.parse()?.let { runCatching { it.validateTarget() }.getOrNull() } else null
            when {
                manual && target == null -> error = "Проверьте четыре значения КБЖУ и указанные пределы."
                !manual && parsedProfile == null -> error = "Проверьте возраст, рост и вес. Возраст укажите целым числом."
                !manual && estimate == null -> error = "Расчёт выходит за рабочие пределы. Проверьте профиль или задайте цели вручную."
                else -> {
                    error = null
                    save({ repo.saveGoals(if (manual) data.profile else parsedProfile,target) },{ saved = true })
                }
            }
        },enabled = !busy,modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text("Сохранить цели") }
        EstimateNote()
        AppCard {
            Text("Только на вашем устройстве",style = MaterialTheme.typography.titleMedium)
            Text("Профиль и дневник сохраняются локально. Аккаунт и интернет не нужны. Удаление приложения может удалить записи. Системная резервная копия iOS может включать данные приложения.",style = MaterialTheme.typography.bodySmall,color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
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
