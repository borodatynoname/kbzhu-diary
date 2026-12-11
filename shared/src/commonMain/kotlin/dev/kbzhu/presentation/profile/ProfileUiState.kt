package dev.kbzhu.presentation.profile

import dev.kbzhu.domain.model.*
import dev.kbzhu.presentation.input.NutritionField
import dev.kbzhu.presentation.input.NutritionInputValues
import org.jetbrains.compose.resources.StringResource

internal enum class ProfileTextField { Age, Height, Weight }
internal data class ProfileFormState(
    val age: String = "", val sex: Sex = Sex.Female, val height: String = "", val weight: String = "",
    val activity: ActivityLevel = ActivityLevel.Sedentary, val goal: WeightGoal = WeightGoal.Maintain,
    val manual: Boolean = false, val nutrition: NutritionInputValues = NutritionInputValues(),
)
internal data class ProfileUiState(
    val form: ProfileFormState = ProfileFormState(),
    val estimate: Nutrition? = null,
    val error: StringResource? = null,
    val saved: Boolean = false,
    val busy: Boolean = false,
)

internal sealed interface ProfileEvent {
    data class ChangeProfileText(val field: ProfileTextField, val value: String) : ProfileEvent
    data class ChangeSex(val value: Sex) : ProfileEvent
    data class ChangeActivity(val value: ActivityLevel) : ProfileEvent
    data class ChangeWeightGoal(val value: WeightGoal) : ProfileEvent
    data class SetManualGoalsEnabled(val value: Boolean) : ProfileEvent
    data class ChangeNutritionTarget(val field: NutritionField, val value: String) : ProfileEvent
    data object SaveGoals : ProfileEvent
}
