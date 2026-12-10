package dev.kbzhu.ui

import dev.kbzhu.ui.components.*

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import dev.kbzhu.ui.theme.ScreenLayoutTokens
import androidx.compose.ui.unit.dp
import dev.kbzhu.presentation.profile.ProfileUiState
import dev.kbzhu.presentation.profile.ProfileEvent
import dev.kbzhu.presentation.profile.ProfileTextField
import dev.kbzhu.domain.model.ActivityLevel
import dev.kbzhu.domain.model.Sex
import dev.kbzhu.domain.model.WeightGoal
import dev.kbzhu.resources.*
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ProfileScreen(state: ProfileUiState, onEvent: (ProfileEvent) -> Unit) {
    val form = state.form
    val manual = form.manual
    val busy = state.busy
    val age = form.age
    val height = form.height
    val weight = form.weight
    val sex = form.sex
    val activity = form.activity
    val goal = form.goal
    Column(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(ScreenLayoutTokens.ContentPadding),verticalArrangement = Arrangement.spacedBy(ScreenLayoutTokens.FormSectionSpacing)) {
        ScreenHeading(stringResource(Res.string.profile), stringResource(Res.string.profile_subtitle))
        AppCard {
            Row(Modifier.fillMaxWidth(),verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,horizontalArrangement = Arrangement.spacedBy(ScreenLayoutTokens.RowSpacing)) {
                Column(Modifier.weight(1f),verticalArrangement = Arrangement.spacedBy(ScreenLayoutTokens.SupportingTextSpacing)) {
                    Text(stringResource(Res.string.manual_goals),style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(Res.string.manual_goals_hint),style = MaterialTheme.typography.bodySmall,color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(manual,{ onEvent(ProfileEvent.SetManualGoalsEnabled(it)) },enabled = !busy)
            }
        }
        if (manual) {
            AppCard {
                Text(stringResource(Res.string.daily_goals),style = MaterialTheme.typography.titleLarge)
                NutritionInputs(form.nutrition,{ field, value -> onEvent(ProfileEvent.ChangeNutritionTarget(field, value)) },!busy)
                Text(stringResource(Res.string.goals_limits_hint),style = MaterialTheme.typography.bodySmall,color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            AppCard {
                Text(stringResource(Res.string.personal_data),style = MaterialTheme.typography.titleLarge)
                Text(stringResource(Res.string.formula_sex),style = MaterialTheme.typography.labelLarge,color = MaterialTheme.colorScheme.onSurfaceVariant)
                SegmentedChoice(sex,Sex.entries,{ if (it == Sex.Male) stringResource(Res.string.male) else stringResource(Res.string.female) },{ onEvent(ProfileEvent.ChangeSex(it)) },!busy)
                DecimalInputField(age,{ onEvent(ProfileEvent.ChangeProfileText(ProfileTextField.Age, it)) },stringResource(Res.string.age_input),!busy)
                Row(horizontalArrangement = Arrangement.spacedBy(ScreenLayoutTokens.RowSpacing)) {
                    DecimalInputField(height,{ onEvent(ProfileEvent.ChangeProfileText(ProfileTextField.Height, it)) },stringResource(Res.string.height_input),!busy,Modifier.weight(1f))
                    DecimalInputField(weight,{ onEvent(ProfileEvent.ChangeProfileText(ProfileTextField.Weight, it)) },stringResource(Res.string.weight_input),!busy,Modifier.weight(1f))
                }
                Text(stringResource(Res.string.profile_limits_hint),style = MaterialTheme.typography.bodySmall,color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            AppCard {
                Text(stringResource(Res.string.activity_and_goal),style = MaterialTheme.typography.titleLarge)
                DropdownChoiceField(stringResource(Res.string.activity_level),activity,ActivityLevel.entries,{ activityName(it) },{ onEvent(ProfileEvent.ChangeActivity(it)) },!busy)
                Text(stringResource(Res.string.weight_goal),style = MaterialTheme.typography.labelLarge,color = MaterialTheme.colorScheme.onSurfaceVariant)
                SegmentedChoice(goal,WeightGoal.entries,{ when (it) {
                    WeightGoal.Lose -> stringResource(Res.string.goal_lose)
                    WeightGoal.Maintain -> stringResource(Res.string.goal_maintain)
                    WeightGoal.Gain -> stringResource(Res.string.goal_gain)
                } },{ onEvent(ProfileEvent.ChangeWeightGoal(it)) },!busy)
            }
            state.estimate?.let { NutritionPreviewCard(it,stringResource(Res.string.estimated_target)) }
        }
        ValidationErrorText(state.error)
        if (state.saved) Text(stringResource(Res.string.goals_saved),color = MaterialTheme.colorScheme.primary)
        Button(onClick = { onEvent(ProfileEvent.SaveGoals) },enabled = !busy,modifier = Modifier.fillMaxWidth().heightIn(min = ScreenLayoutTokens.MinimumPrimaryButtonHeight)) { Text(stringResource(Res.string.save_goals)) }
        NutritionEstimateNote()
        AppCard {
            Text(stringResource(Res.string.local_only),style = MaterialTheme.typography.titleMedium)
            Text(stringResource(Res.string.local_storage_hint),style = MaterialTheme.typography.bodySmall,color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(ProfileLayoutTokens.EndSpacing))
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

private object ProfileLayoutTokens {
    val EndSpacing = 12.dp
}
