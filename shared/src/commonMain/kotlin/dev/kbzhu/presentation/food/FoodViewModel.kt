package dev.kbzhu.presentation.food

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.kbzhu.domain.usecase.*
import dev.kbzhu.domain.validation.FoodLimits
import dev.kbzhu.domain.validation.PortionLimits
import dev.kbzhu.presentation.formatting.formatEditableNumber
import dev.kbzhu.presentation.input.*
import dev.kbzhu.presentation.navigation.AddFoodSession
import dev.kbzhu.presentation.operation.*
import dev.kbzhu.resources.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

internal class FoodViewModel(
    observe: ObserveDiaryUseCase,
    private val saveFood: SaveFoodUseCase,
    private val deleteFood: DeleteFoodUseCase,
    private val addEntry: AddDiaryEntryUseCase,
    private val calculatePortion: CalculatePortionNutritionUseCase,
    operations: OperationStatus,
    visit: AddFoodSession,
    private val persistence: FoodDraftPersistence,
) : ViewModel() {
    private val diary = observe()
    private val restored = persistence.read()
    private var pendingCreate = restored?.pendingCreate == true
    private var pendingEntry = restored?.pendingEntry == true
    private val mutableState = MutableStateFlow(FoodUiState(visit.date,
        if (pendingCreate) FoodInputMode.Library else restored?.mode ?: if (diary.value.foods.isEmpty()) FoodInputMode.Create else FoodInputMode.Library,
        search = restored?.search.orEmpty(), selectedId = if (pendingCreate) null else restored?.selectedId,
        grams = restored?.grams ?: formatEditableNumber(FoodLimits.REFERENCE_MASS_GRAMS), newFood = restored?.form ?: FoodFormState(), completed = pendingEntry))
    val state = mutableState.asStateFlow()
    private val mutations = FeatureMutations(viewModelScope, operations) { busy -> mutableState.update { it.copy(busy = busy) } }
    val effect = mutations.effect

    init {
        refresh()
        if (pendingCreate) { pendingCreate = false; persist(); mutations.success(FeatureEffectAction.ShowMessage, Res.string.interrupted_food_save) }
        if (pendingEntry) mutations.success(FeatureEffectAction.DiaryEntryAdded, Res.string.interrupted_diary_save)
        viewModelScope.launch { diary.collect { refresh() } }
    }
    fun onEvent(event: FoodEvent) {
        when (event) {
            is FoodEvent.ChangeInputMode -> setMode(event.value)
            is FoodEvent.ChangeSearchQuery -> setSearch(event.value)
            is FoodEvent.SelectFood -> selectFood(event.id)
            is FoodEvent.ChangePortionGrams -> setGrams(event.value)
            is FoodEvent.ChangeNewFoodName -> setName(event.value)
            is FoodEvent.ChangeNewFoodNutrient -> setNutrition(event.field, event.value)
            is FoodEvent.EditFood -> editFood(event.id)
            is FoodEvent.ChangeEditedFoodName -> editName(event.value)
            is FoodEvent.ChangeEditedFoodNutrient -> editNutrition(event.field, event.value)
            is FoodEvent.RequestFoodDeletion -> requestDelete(event.id)
            FoodEvent.SaveNewFood -> saveNewFood()
            FoodEvent.AddDiaryEntry -> addSelected()
            FoodEvent.SaveEditedFood -> saveEdit()
            FoodEvent.DismissFoodEditor -> dismissEdit()
            FoodEvent.ConfirmFoodDeletion -> confirmDelete()
            FoodEvent.DismissFoodDeletion -> dismissDelete()
        }
    }
    fun consumeEffect(id: Long) = mutations.consume(id)
    fun setDate(date: LocalDate) { mutableState.update { it.copy(date = date) } }
    fun setMode(mode: FoodInputMode) { if (!mutations.busy && !state.value.completed) update { copy(mode = mode, selectedId = null, portionError = null) } }
    fun setSearch(value: String) { if (!mutations.busy) update { copy(search = value) } }
    fun selectFood(id: String?) { if (!mutations.busy) update { copy(selectedId = id, grams = formatEditableNumber(FoodLimits.REFERENCE_MASS_GRAMS), portionError = null) } }
    fun setGrams(value: String) { if (!mutations.busy) update { copy(grams = value, portionError = null) } }
    fun setName(value: String) { if (!mutations.busy) update { copy(newFood = newFood.copy(name = value, error = null)) } }
    fun setNutrition(field: NutritionField, value: String) { if (!mutations.busy) update { copy(newFood = newFood.copy(nutrition = newFood.nutrition.changed(field, value), error = null)) } }

    fun saveNewFood() {
        if (mutations.busy || state.value.completed || state.value.mode != FoodInputMode.Create) return
        val form = state.value.newFood
        val error = validationError(form)
        if (error != null) { update { copy(newFood = form.copy(error = error)) }; return }
        mutations.run {
            pendingCreate = true; persist()
            try {
                val food = saveFood(name = form.name, nutrition = requireNotNull(form.nutrition.parse()))
                pendingCreate = false
                update { copy(mode = FoodInputMode.Library, selectedId = food.id, grams = formatEditableNumber(FoodLimits.REFERENCE_MASS_GRAMS), newFood = FoodFormState()) }
                mutations.success()
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { pendingCreate = false; persist(); throw e }
        }
    }
    fun addSelected() {
        if (mutations.busy || state.value.completed) return
        val selected = state.value.selected ?: return
        val amount = parseDecimalInput(state.value.grams)
        if (amount == null || amount <= 0 || amount > PortionLimits.MAX_MASS_GRAMS) { update { copy(portionError = Res.string.error_portion) }; return }
        val date = state.value.date
        mutations.run {
            pendingEntry = true; persist()
            try {
                addEntry(selected.id, date, amount)
                update { copy(completed = true) }
                mutations.success(FeatureEffectAction.DiaryEntryAdded)
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { pendingEntry = false; persist(); throw e }
        }
    }
    fun editFood(id: String) {
        if (mutations.busy) return
        val food = diary.value.foods.firstOrNull { it.id == id } ?: return
        update { copy(editing = FoodEditorState(id, FoodFormState(food.name, NutritionInputValues.from(food.per100g)))) }
    }
    fun dismissEdit() { if (!mutations.busy) update { copy(editing = null) } }
    fun editName(value: String) { if (!mutations.busy) update { copy(editing = editing?.let { it.copy(form = it.form.copy(name = value, error = null)) }) } }
    fun editNutrition(field: NutritionField, value: String) { if (!mutations.busy) update { copy(editing = editing?.let { it.copy(form = it.form.copy(nutrition = it.form.nutrition.changed(field, value), error = null)) }) } }
    fun saveEdit() {
        if (mutations.busy) return
        val editor = state.value.editing ?: return
        val error = validationError(editor.form)
        if (error != null) { update { copy(editing = editor.copy(form = editor.form.copy(error = error))) }; return }
        mutations.run { saveFood(editor.id, editor.form.name, requireNotNull(editor.form.nutrition.parse())); update { copy(editing = null) }; mutations.success() }
    }
    fun requestDelete(id: String) { if (!mutations.busy) update { copy(deleting = diary.value.foods.firstOrNull { it.id == id }) } }
    fun dismissDelete() { if (!mutations.busy) update { copy(deleting = null) } }
    fun confirmDelete() {
        if (mutations.busy) return
        val food = state.value.deleting ?: return
        mutations.run { deleteFood(food.id); update { copy(deleting = null) }; mutations.success() }
    }
    private fun validationError(form: FoodFormState) = when {
        form.name.trim().isEmpty() || form.name.trim().length > FoodLimits.MAX_NAME_LENGTH -> Res.string.error_food_name
        form.nutrition.parse()?.let { runCatching { it.validateFood() }.isSuccess } != true -> Res.string.error_food_nutrition
        else -> null
    }
    private fun update(transform: FoodUiState.() -> FoodUiState) { mutableState.update { it.transform() }; refresh(); persist() }
    private fun refresh() {
        val foods = diary.value.foods
        mutableState.update { old ->
            val selected = foods.firstOrNull { it.id == old.selectedId }
            val amount = parseDecimalInput(old.grams)?.takeIf { it > 0 && it <= PortionLimits.MAX_MASS_GRAMS }
            old.copy(foods = foods.filter { it.name.contains(old.search.trim(), ignoreCase = true) }.sortedBy { it.name.lowercase() },
                hasFoods = foods.isNotEmpty(), selected = selected,
                selectedId = old.selectedId?.takeIf { selected != null }, preview = if (selected != null && amount != null) calculatePortion(selected.per100g, amount) else null)
        }
    }
    private fun persist() { val s = state.value; persistence.write(StoredFoodDraft(s.mode, s.newFood.copy(error = null), s.selectedId, s.grams, s.search, pendingCreate, pendingEntry)) }
}
