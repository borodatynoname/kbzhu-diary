package dev.kbzhu.presentation.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.kbzhu.domain.model.*
import dev.kbzhu.domain.usecase.*
import dev.kbzhu.presentation.input.*
import dev.kbzhu.presentation.formatting.formatEditableNumber
import dev.kbzhu.presentation.operation.*
import dev.kbzhu.resources.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

internal class ProfileViewModel(
    observe: ObserveDiaryUseCase,
    private val calculate: CalculateDailyNutritionUseCase,
    private val saveGoals: SaveNutritionGoalsUseCase,
    operations: OperationStatus,
) : ViewModel() {
    private val diary = observe()
    private var baselineProfile = diary.value.profile
    private var baselineManual = diary.value.manualTarget
    private var dirty = false
    private val mutableState = MutableStateFlow(fromSnapshot(diary.value))
    val state = mutableState.asStateFlow()
    private val mutations = FeatureMutations(viewModelScope, operations) { busy -> mutableState.update { it.copy(busy = busy) } }
    val effect = mutations.effect

    init {
        viewModelScope.launch { diary.collect { snapshot ->
            val changed = snapshot.profile != baselineProfile || snapshot.manualTarget != baselineManual
            baselineProfile = snapshot.profile; baselineManual = snapshot.manualTarget
            if (changed && !dirty && !mutations.busy) mutableState.value = fromSnapshot(snapshot)
        } }
    }
    fun onEvent(event: ProfileEvent) {
        when (event) {
            is ProfileEvent.ChangeProfileText -> text(event.field, event.value)
            is ProfileEvent.ChangeSex -> sex(event.value)
            is ProfileEvent.ChangeActivity -> activity(event.value)
            is ProfileEvent.ChangeWeightGoal -> goal(event.value)
            is ProfileEvent.SetManualGoalsEnabled -> manual(event.value)
            is ProfileEvent.ChangeNutritionTarget -> nutrition(event.field, event.value)
            ProfileEvent.SaveGoals -> save()
        }
    }
    fun consumeEffect(id: Long) = mutations.consume(id)
    private fun edit(transform: ProfileFormState.() -> ProfileFormState) {
        if (mutations.busy) return
        dirty = true
        mutableState.update { val form = it.form.transform(); it.copy(form = form, estimate = estimate(form), error = null, saved = false) }
    }
    fun text(field: ProfileTextField, value: String) = edit { when (field) {
        ProfileTextField.Age -> copy(age = value)
        ProfileTextField.Height -> copy(height = value)
        ProfileTextField.Weight -> copy(weight = value)
    } }
    fun sex(value: Sex) = edit { copy(sex = value) }
    fun activity(value: ActivityLevel) = edit { copy(activity = value) }
    fun goal(value: WeightGoal) = edit { copy(goal = value) }
    fun manual(value: Boolean) = edit { copy(manual = value) }
    fun nutrition(field: NutritionField, value: String) = edit { copy(nutrition = nutrition.changed(field, value)) }

    fun save() {
        if (mutations.busy || state.value.saved && !dirty) return
        val form = state.value.form
        val profile = profile(form)
        val target = if (form.manual) form.nutrition.parse()?.let { runCatching { it.validateTarget() }.getOrNull() } else null
        val error = when {
            form.manual && target == null -> Res.string.error_manual_goals
            !form.manual && profile == null -> Res.string.error_profile
            !form.manual && estimate(form) == null -> Res.string.error_estimated_target
            else -> null
        }
        mutableState.update { it.copy(error = error, saved = false) }
        if (error != null) return
        mutations.run {
            saveGoals(if (form.manual) diary.value.profile else profile, target)
            val snapshot = diary.value
            baselineProfile = snapshot.profile; baselineManual = snapshot.manualTarget
            dirty = false
            val savedForm = if (form.manual) form.copy(nutrition = NutritionInputValues.from(snapshot.manualTarget)) else fromSnapshot(snapshot).form
            mutableState.value = ProfileUiState(savedForm, estimate(savedForm), saved = true, busy = true)
            mutations.success()
        }
    }
    private fun profile(form: ProfileFormState): UserProfile? = runCatching {
        UserProfile(requireNotNull(form.age.trim().toIntOrNull()), form.sex,
            requireNotNull(parseDecimalInput(form.height)), requireNotNull(parseDecimalInput(form.weight)), form.activity, form.goal)
    }.getOrNull()
    private fun estimate(form: ProfileFormState): Nutrition? = profile(form)?.let { runCatching { calculate(it) }.getOrNull() }
    private fun fromSnapshot(snapshot: DiarySnapshot): ProfileUiState {
        val profile = snapshot.profile
        val form = ProfileFormState(profile?.age?.toString().orEmpty(), profile?.sex ?: Sex.Female,
            profile?.heightCm?.let(::formatEditableNumber).orEmpty(), profile?.weightKg?.let(::formatEditableNumber).orEmpty(),
            profile?.activity ?: ActivityLevel.Sedentary, profile?.goal ?: WeightGoal.Maintain,
            snapshot.manualTarget != null, NutritionInputValues.from(snapshot.target, editable = snapshot.manualTarget != null))
        return ProfileUiState(form, estimate(form))
    }
}
