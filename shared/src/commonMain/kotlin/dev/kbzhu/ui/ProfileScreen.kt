package dev.kbzhu.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.koin.core.scope.Scope
import org.koin.compose.koinInject
import dev.kbzhu.domain.model.DiarySnapshot
import dev.kbzhu.domain.usecase.CalculateDailyNutritionUseCase
import dev.kbzhu.domain.usecase.SaveNutritionGoalsUseCase
import dev.kbzhu.domain.model.ActivityLevel
import dev.kbzhu.domain.model.Sex
import dev.kbzhu.domain.model.UserProfile
import dev.kbzhu.domain.model.WeightGoal
import dev.kbzhu.presentation.formatting.formatCalories
import dev.kbzhu.presentation.formatting.formatEditableNumber
import dev.kbzhu.presentation.formatting.formatGrams
import dev.kbzhu.presentation.input.parseDecimalInput
import dev.kbzhu.resources.*
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ProfileScreen(data: DiarySnapshot, diaryScope: Scope, busy: Boolean, save: SaveAction) {
    val calculateDailyNutrition = koinInject<CalculateDailyNutritionUseCase>(scope = diaryScope)
    val saveGoals = koinInject<SaveNutritionGoalsUseCase>(scope = diaryScope)
    val profile = data.profile
    var age by remember(profile) { mutableStateOf(profile?.age?.toString().orEmpty()) }
    var height by remember(profile) { mutableStateOf(profile?.heightCm?.let(::formatEditableNumber).orEmpty()) }
    var weight by remember(profile) { mutableStateOf(profile?.weightKg?.let(::formatEditableNumber).orEmpty()) }
    var sex by remember(profile) { mutableStateOf(profile?.sex ?: Sex.Female) }
    var activity by remember(profile) { mutableStateOf(profile?.activity ?: ActivityLevel.Sedentary) }
    var goal by remember(profile) { mutableStateOf(profile?.goal ?: WeightGoal.Maintain) }
    var manual by remember(data.manualTarget) { mutableStateOf(data.manualTarget != null) }
    val fields = remember(data.manualTarget, profile) {
        NutritionFields(data.target).also { inputs ->
            // Derived estimates are display values; preserve all digits of an existing manual goal.
            if (data.manualTarget == null) data.target?.let { estimate ->
                inputs.calories = formatCalories(estimate.calories)
                inputs.protein = formatGrams(estimate.protein)
                inputs.fat = formatGrams(estimate.fat)
                inputs.carbs = formatGrams(estimate.carbs)
            }
        }
    }
    var error by remember { mutableStateOf<StringResource?>(null) }
    var saved by remember { mutableStateOf(false) }
    val parsedProfile = runCatching {
        UserProfile(age.trim().toInt(), sex, parseDecimalInput(height) ?: error("height"),
            parseDecimalInput(weight) ?: error("weight"), activity, goal)
    }.getOrNull()
    val estimate = parsedProfile?.let { runCatching { calculateDailyNutrition(it) }.getOrNull() }
    Column(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(20.dp),verticalArrangement = Arrangement.spacedBy(18.dp)) {
        ScreenHeading(stringResource(Res.string.profile), stringResource(Res.string.profile_subtitle))
        AppCard {
            Row(Modifier.fillMaxWidth(),verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f),verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(Res.string.manual_goals),style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(Res.string.manual_goals_hint),style = MaterialTheme.typography.bodySmall,color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(manual,{ manual = it; error = null; saved = false },enabled = !busy)
            }
        }
        if (manual) {
            AppCard {
                Text(stringResource(Res.string.daily_goals),style = MaterialTheme.typography.titleLarge)
                NutritionInputs(fields,!busy)
                Text(stringResource(Res.string.goals_limits_hint),style = MaterialTheme.typography.bodySmall,color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            AppCard {
                Text(stringResource(Res.string.personal_data),style = MaterialTheme.typography.titleLarge)
                Text(stringResource(Res.string.formula_sex),style = MaterialTheme.typography.labelLarge,color = MaterialTheme.colorScheme.onSurfaceVariant)
                SegmentedOptions(sex,Sex.entries,{ if (it == Sex.Male) stringResource(Res.string.male) else stringResource(Res.string.female) },{ sex = it; saved = false },!busy)
                NumberField(age,{ age = it; saved = false },stringResource(Res.string.age_input),!busy)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    NumberField(height,{ height = it; saved = false },stringResource(Res.string.height_input),!busy,Modifier.weight(1f))
                    NumberField(weight,{ weight = it; saved = false },stringResource(Res.string.weight_input),!busy,Modifier.weight(1f))
                }
                Text(stringResource(Res.string.profile_limits_hint),style = MaterialTheme.typography.bodySmall,color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            AppCard {
                Text(stringResource(Res.string.activity_and_goal),style = MaterialTheme.typography.titleLarge)
                Choice(stringResource(Res.string.activity_level),activity,ActivityLevel.entries,{ activityName(it) },{ activity = it; saved = false },!busy)
                Text(stringResource(Res.string.weight_goal),style = MaterialTheme.typography.labelLarge,color = MaterialTheme.colorScheme.onSurfaceVariant)
                SegmentedOptions(goal,WeightGoal.entries,{ when (it) {
                    WeightGoal.Lose -> stringResource(Res.string.goal_lose)
                    WeightGoal.Maintain -> stringResource(Res.string.goal_maintain)
                    WeightGoal.Gain -> stringResource(Res.string.goal_gain)
                } },{ goal = it; saved = false },!busy)
            }
            estimate?.let { NutritionPreview(it,stringResource(Res.string.estimated_target)) }
        }
        ErrorText(error)
        if (saved) Text(stringResource(Res.string.goals_saved),color = MaterialTheme.colorScheme.primary)
        Button(onClick = {
            saved = false
            val target = if (manual) fields.parse()?.let { runCatching { it.validateTarget() }.getOrNull() } else null
            when {
                manual && target == null -> error = Res.string.error_manual_goals
                !manual && parsedProfile == null -> error = Res.string.error_profile
                !manual && estimate == null -> error = Res.string.error_estimated_target
                else -> {
                    error = null
                    save({ saveGoals(if (manual) data.profile else parsedProfile,target) },{ saved = true })
                }
            }
        },enabled = !busy,modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(stringResource(Res.string.save_goals)) }
        EstimateNote()
        AppCard {
            Text(stringResource(Res.string.local_only),style = MaterialTheme.typography.titleMedium)
            Text(stringResource(Res.string.local_storage_hint),style = MaterialTheme.typography.bodySmall,color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun activityName(activity: ActivityLevel): String = when (activity) {
    ActivityLevel.Sedentary -> stringResource(Res.string.activity_sedentary)
    ActivityLevel.Light -> stringResource(Res.string.activity_light)
    ActivityLevel.Moderate -> stringResource(Res.string.activity_moderate)
    ActivityLevel.High -> stringResource(Res.string.activity_high)
    ActivityLevel.VeryHigh -> stringResource(Res.string.activity_very_high)
}
