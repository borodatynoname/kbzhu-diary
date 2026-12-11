package dev.kbzhu.presentation.diary

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.kbzhu.domain.time.DateSource
import dev.kbzhu.domain.usecase.*
import dev.kbzhu.domain.validation.PortionLimits
import dev.kbzhu.presentation.formatting.formatEditableNumber
import dev.kbzhu.presentation.input.parseDecimalInput
import dev.kbzhu.presentation.operation.*
import dev.kbzhu.resources.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

internal class DiaryViewModel(
    observe: ObserveDiaryUseCase,
    private val updatePortion: UpdateDiaryPortionUseCase,
    private val deleteEntry: DeleteDiaryEntryUseCase,
    private val calculatePortion: CalculatePortionNutritionUseCase,
    dates: DateSource,
    private val operations: OperationStatus,
) : ViewModel() {
    private val diary = observe()
    private val mutableState = MutableStateFlow(DiaryUiState(dates.today(), dates.today()))
    val state = mutableState.asStateFlow()
    private val mutations = FeatureMutations(viewModelScope, operations) { busy -> mutableState.update { it.copy(busy = busy) } }
    val effect = mutations.effect

    init { refresh(); viewModelScope.launch { diary.collect { refresh() } } }
    fun onEvent(event: DiaryEvent) {
        when (event) {
            is DiaryEvent.SelectDate -> selectDate(event.date)
            is DiaryEvent.EditPortion -> edit(event.id)
            is DiaryEvent.RequestEntryDeletion -> requestDelete(event.id)
            is DiaryEvent.ChangePortionGrams -> changeGrams(event.value)
            DiaryEvent.SavePortion -> savePortion()
            DiaryEvent.DismissPortionEditor -> dismissEdit()
            DiaryEvent.ConfirmEntryDeletion -> confirmDelete()
            DiaryEvent.DismissEntryDeletion -> dismissDelete()
        }
    }
    fun consumeEffect(id: Long) = mutations.consume(id)

    fun setSelection(date: LocalDate, today: LocalDate) {
        val selected = date.coerceAtMost(today)
        mutableState.update { it.copy(date = selected, today = today,
            editing = if (selected == it.date || it.busy) it.editing else null,
            deleting = if (selected == it.date || it.busy) it.deleting else null) }
        refresh()
    }

    fun selectDate(date: LocalDate): Boolean {
        if (operations.busy.value || date > state.value.today) return false
        setSelection(date, state.value.today)
        return true
    }

    fun edit(entryId: String) {
        if (mutations.busy) return
        val entry = state.value.entries.firstOrNull { it.id == entryId } ?: return
        mutableState.update { it.copy(editing = PortionEditorState(entry, formatEditableNumber(entry.grams), entry.nutrition)) }
    }
    fun dismissEdit() { if (!mutations.busy) mutableState.update { it.copy(editing = null) } }
    fun changeGrams(value: String) {
        if (mutations.busy) return
        mutableState.update { state -> state.copy(editing = state.editing?.let { it.copy(grams = value, preview = preview(it.entry.per100g, value), error = null) }) }
    }
    fun savePortion() {
        if (mutations.busy) return
        val editing = state.value.editing ?: return
        val grams = parseDecimalInput(editing.grams)
        if (grams == null || grams <= 0 || grams > PortionLimits.MAX_MASS_GRAMS) {
            mutableState.update { it.copy(editing = editing.copy(error = Res.string.error_portion)) }; return
        }
        mutations.run {
            updatePortion(editing.entry.id, grams)
            mutableState.update { it.copy(editing = null) }; mutations.success()
        }
    }
    fun requestDelete(entryId: String) {
        if (!mutations.busy) mutableState.update { it.copy(deleting = it.entries.firstOrNull { entry -> entry.id == entryId }) }
    }
    fun dismissDelete() { if (!mutations.busy) mutableState.update { it.copy(deleting = null) } }
    fun confirmDelete() {
        if (mutations.busy) return
        val entry = state.value.deleting ?: return
        mutations.run { deleteEntry(entry.id); mutableState.update { it.copy(deleting = null) }; mutations.success() }
    }
    private fun preview(nutrition: dev.kbzhu.domain.model.Nutrition, text: String) =
        parseDecimalInput(text)?.takeIf { it > 0 && it <= PortionLimits.MAX_MASS_GRAMS }?.let { calculatePortion(nutrition, it) }

    private fun refresh() {
        val snapshot = diary.value
        mutableState.update { old -> old.copy(entries = snapshot.entriesOn(old.date), total = snapshot.totalsOn(old.date),
            target = snapshot.target, markedDates = snapshot.entries.map { it.date }.toSet(),
            editing = old.editing?.takeIf { old.busy || snapshot.entries.any { entry -> entry.id == it.entry.id } },
            deleting = old.deleting?.takeIf { old.busy || snapshot.entries.any { entry -> entry.id == it.id } }) }
    }
}
