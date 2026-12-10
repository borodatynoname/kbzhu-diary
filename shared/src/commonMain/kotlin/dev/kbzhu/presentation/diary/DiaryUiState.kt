package dev.kbzhu.presentation.diary

import dev.kbzhu.domain.model.DiaryEntry
import dev.kbzhu.domain.model.Nutrition
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource

internal data class PortionEditorState(
    val entry: DiaryEntry,
    val grams: String,
    val preview: Nutrition? = null,
    val error: StringResource? = null,
)

internal data class DiaryUiState(
    val date: LocalDate,
    val today: LocalDate,
    val entries: List<DiaryEntry> = emptyList(),
    val markedDates: Set<LocalDate> = emptySet(),
    val total: Nutrition = Nutrition.Zero,
    val target: Nutrition? = null,
    val editing: PortionEditorState? = null,
    val deleting: DiaryEntry? = null,
    val busy: Boolean = false,
)

internal sealed interface DiaryEvent {
    data class SelectDate(val date: LocalDate) : DiaryEvent
    data class EditPortion(val id: String) : DiaryEvent
    data class RequestEntryDeletion(val id: String) : DiaryEvent
    data class ChangePortionGrams(val value: String) : DiaryEvent
    data object SavePortion : DiaryEvent
    data object DismissPortionEditor : DiaryEvent
    data object ConfirmEntryDeletion : DiaryEvent
    data object DismissEntryDeletion : DiaryEvent
}
