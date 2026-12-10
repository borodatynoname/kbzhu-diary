package dev.kbzhu.ui

import dev.kbzhu.ui.components.*

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import dev.kbzhu.ui.theme.*
import androidx.compose.ui.unit.dp
import dev.kbzhu.presentation.diary.DiaryUiState
import dev.kbzhu.presentation.diary.DiaryEvent
import dev.kbzhu.presentation.diary.PortionEditorState
import dev.kbzhu.presentation.formatting.formatCalories
import dev.kbzhu.presentation.formatting.formatGrams
import dev.kbzhu.resources.*
import kotlin.time.Instant
import kotlinx.datetime.*
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun DiaryScreen(state: DiaryUiState, onEvent: (DiaryEvent) -> Unit, openAdd: () -> Unit) {
    var datePicker by remember { mutableStateOf(false) }
    val date = state.date
    val today = state.today
    val busy = state.busy
    val entries = state.entries
    val total = state.total
    val selectDate: (LocalDate) -> Unit = { onEvent(DiaryEvent.SelectDate(it)) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = ScreenLayoutTokens.FloatingActionContentPadding, verticalArrangement = Arrangement.spacedBy(ScreenLayoutTokens.SectionSpacing)) {
        item { ScreenHeading(stringResource(Res.string.diary_title), if (date == today) stringResource(Res.string.today_date, dateLabel(date)) else dateLabel(date)) }
        item { WeekCalendar(state.markedDates, date, today, selectDate, { datePicker = true }, busy) }
        item {
            AppCard {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(Res.string.calories_amount, formatCalories(total.calories)), style = MaterialTheme.typography.headlineMedium)
                    state.target?.let { Text(stringResource(Res.string.target_calories, formatCalories(it.calories)), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
                state.target?.let { target ->
                    LinearProgressIndicator(progress = { (total.calories / target.calories).toFloat().coerceIn(0f,1f) },
                        modifier = Modifier.fillMaxWidth(), trackColor = MaterialTheme.colorScheme.surfaceContainerHighest, gapSize = ProgressIndicatorTokens.Gap, drawStopIndicator = {})
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(Res.string.protein_amount, formatGrams(total.protein)), style = MaterialTheme.typography.labelLarge, color = themedNutrientColor(ProteinColor))
                    Text(stringResource(Res.string.fat_amount, formatGrams(total.fat)), style = MaterialTheme.typography.labelLarge, color = themedNutrientColor(FatColor))
                    Text(stringResource(Res.string.carbs_amount, formatGrams(total.carbs)), style = MaterialTheme.typography.labelLarge, color = themedNutrientColor(CarbsColor))
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(Res.string.entries_for_day), style = MaterialTheme.typography.titleLarge)
                Text("${entries.size}", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (entries.isEmpty()) item {
            AppCard {
                Text(stringResource(Res.string.entries_empty), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(Res.string.entries_empty_hint), color = MaterialTheme.colorScheme.onSurfaceVariant)
                Button(onClick = openAdd, enabled = !busy) { LineIcon(AppIcon.Plus); Spacer(Modifier.width(ScreenLayoutTokens.ActionIconSpacing)); Text(stringResource(Res.string.add_food)) }
            }
        }
        items(entries, key = { it.id }) { entry ->
            AppCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(ScreenLayoutTokens.RowSpacing), verticalAlignment = Alignment.CenterVertically) {
                    FoodPlaceholderIcon()
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(ScreenLayoutTokens.SupportingTextSpacing)) {
                        Text(entry.foodName, style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(Res.string.grams_amount, formatGrams(entry.grams)), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(formatCalories(entry.nutrition.calories), style = MaterialTheme.typography.titleLarge)
                        Text(stringResource(Res.string.unit_kcal), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Text(stringResource(Res.string.macro_summary, formatGrams(entry.nutrition.protein), formatGrams(entry.nutrition.fat), formatGrams(entry.nutrition.carbs)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row {
                    TextButton(onClick = { onEvent(DiaryEvent.EditPortion(entry.id)) }, enabled = !busy) { Text(stringResource(Res.string.edit_portion)) }
                    TextButton(onClick = { onEvent(DiaryEvent.RequestEntryDeletion(entry.id)) }, enabled = !busy, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant)) { Text(stringResource(Res.string.delete)) }
                }
            }
        }
    }
    if (datePicker) CalendarDialog(date, today, { datePicker = false }, { selectDate(it); datePicker = false })
    state.editing?.let { editor ->
        PortionDialog(editor, busy, { onEvent(DiaryEvent.DismissPortionEditor) }, { onEvent(DiaryEvent.ChangePortionGrams(it)) }, { onEvent(DiaryEvent.SavePortion) })
    }
    state.deleting?.let { entry ->
        DeleteConfirmationDialog(stringResource(Res.string.delete_entry_title), stringResource(Res.string.delete_entry_message, entry.foodName, formatGrams(entry.grams)), busy,
            { onEvent(DiaryEvent.DismissEntryDeletion) }, { onEvent(DiaryEvent.ConfirmEntryDeletion) })
    }
}

@Composable
private fun WeekCalendar(markedDates: Set<LocalDate>, date: LocalDate, today: LocalDate, selectDate: (LocalDate) -> Unit, openCalendar: () -> Unit, busy: Boolean) {
    val start = weekStart(date)
    AppCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { selectDate(date.minus(WeekCalendarTokens.DaysPerWeek,DateTimeUnit.DAY)) }, enabled = !busy) { LineIcon(AppIcon.Back, stringResource(Res.string.previous_week)) }
            TextButton(onClick = openCalendar, enabled = !busy, modifier = Modifier.weight(1f)) {
                Text(monthLabel(date), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.width(WeekCalendarTokens.MonthIconSpacing)); LineIcon(AppIcon.Calendar, modifier = Modifier.size(WeekCalendarTokens.MonthIconSize))
            }
            IconButton(onClick = { selectDate(minOf(date.plus(WeekCalendarTokens.DaysPerWeek,DateTimeUnit.DAY),today)) }, enabled = start.plus(WeekCalendarTokens.DaysPerWeek,DateTimeUnit.DAY) <= today && !busy) { LineIcon(AppIcon.Next, stringResource(Res.string.next_week)) }
        }
        Row(Modifier.fillMaxWidth()) {
            repeat(WeekCalendarTokens.DaysPerWeek) { index ->
                val day = start.plus(index,DateTimeUnit.DAY)
                val selected = day == date
                val dayDescription = dateLabel(day)
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(ScreenLayoutTokens.SupportingTextSpacing)) {
                    Text(weekdayLabels()[index], style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextButton(onClick = { selectDate(day) }, enabled = day <= today && !busy,
                        modifier = Modifier.fillMaxWidth().heightIn(min = WeekCalendarTokens.MinimumDayTouchHeight).semantics(mergeDescendants = true) {
                            contentDescription = dayDescription
                            this.selected = selected
                            if (day > today || busy) disabled()
                        },
                        shape = CircleShape, contentPadding = PaddingValues(),
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        )) {
                        Column(Modifier.size(WeekCalendarTokens.DayCircleSize).background(
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape),
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Text(day.day.toString(), style = MaterialTheme.typography.titleMedium)
                            Box(Modifier.size(WeekCalendarTokens.EntryMarkerSize).background(
                                if (day !in markedDates) androidx.compose.ui.graphics.Color.Transparent
                                else if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary, CircleShape))
                        }
                    }
                }
            }
        }
        if (date != today) TextButton(onClick = { selectDate(today) }, enabled = !busy, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text(stringResource(Res.string.return_today)) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CalendarDialog(date: LocalDate, today: LocalDate, dismiss: () -> Unit, confirm: (LocalDate) -> Unit) {
    val state = remember(date,today) { DatePickerState(locale = russianCalendarLocale(),
        initialSelectedDateMillis = date.atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds(),
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = Instant.fromEpochMilliseconds(utcTimeMillis).toLocalDateTime(TimeZone.UTC).date <= today
        }) }
    DatePickerDialog(onDismissRequest = dismiss,
        confirmButton = { TextButton(onClick = { state.selectedDateMillis?.let { confirm(Instant.fromEpochMilliseconds(it).toLocalDateTime(TimeZone.UTC).date) } }) { Text(stringResource(Res.string.choose)) } },
        dismissButton = { TextButton(onClick = dismiss) { Text(stringResource(Res.string.cancel)) } }) {
        DatePicker(state = state, showModeToggle = false, title = { Text(stringResource(Res.string.choose_day),Modifier.padding(DiaryDialogTokens.CalendarTitlePadding)) })
    }
}

@Composable
private fun PortionDialog(editor: PortionEditorState, busy: Boolean, dismiss: () -> Unit, changeGrams: (String) -> Unit, confirm: () -> Unit) {
    AlertDialog(onDismissRequest = { if (!busy) dismiss() }, title = { Text(stringResource(Res.string.edit_portion)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(DiaryDialogTokens.ContentSpacing)) {
                Text(editor.entry.foodName, style = MaterialTheme.typography.titleMedium)
                DecimalInputField(editor.grams,changeGrams,stringResource(Res.string.portion_grams),!busy)
                editor.preview?.let { NutritionPreviewCard(it) }
                ValidationErrorText(editor.error)
            }
        },
        confirmButton = { TextButton(onClick = confirm,enabled = !busy) { Text(stringResource(Res.string.save)) } },
        dismissButton = { TextButton(onClick = dismiss,enabled = !busy) { Text(stringResource(Res.string.cancel)) } })
}

private object WeekCalendarTokens {
    const val DaysPerWeek = 7
    val MonthIconSpacing = 7.dp
    val MonthIconSize = 19.dp
    val MinimumDayTouchHeight = 48.dp
    val DayCircleSize = 36.dp
    val EntryMarkerSize = 4.dp
}

private object DiaryDialogTokens {
    val CalendarTitlePadding = 24.dp
    val ContentSpacing = 14.dp
}
