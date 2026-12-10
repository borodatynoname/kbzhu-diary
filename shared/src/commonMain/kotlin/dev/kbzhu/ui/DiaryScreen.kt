package dev.kbzhu.ui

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
import androidx.compose.ui.unit.dp
import dev.kbzhu.domain.usecase.CalculatePortionNutritionUseCase
import dev.kbzhu.domain.usecase.UpdateDiaryPortionUseCase
import dev.kbzhu.domain.usecase.DeleteDiaryEntryUseCase
import org.koin.core.scope.Scope
import org.koin.compose.koinInject
import dev.kbzhu.domain.model.DiarySnapshot
import dev.kbzhu.domain.model.DiaryEntry
import dev.kbzhu.domain.validation.PortionLimits
import dev.kbzhu.presentation.formatting.formatCalories
import dev.kbzhu.presentation.formatting.formatEditableNumber
import dev.kbzhu.presentation.formatting.formatGrams
import dev.kbzhu.presentation.input.parseDecimalInput
import dev.kbzhu.resources.*
import kotlin.time.Instant
import kotlinx.datetime.*
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun DiaryScreen(
    data: DiarySnapshot, diaryScope: Scope, date: LocalDate, today: LocalDate,
    selectDate: (LocalDate) -> Unit, openAdd: () -> Unit, busy: Boolean, save: SaveAction,
) {
    val calculatePortion = koinInject<CalculatePortionNutritionUseCase>(scope = diaryScope)
    val updatePortion = koinInject<UpdateDiaryPortionUseCase>(scope = diaryScope)
    val deleteEntry = koinInject<DeleteDiaryEntryUseCase>(scope = diaryScope)
    var datePicker by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<DiaryEntry?>(null) }
    var deleting by remember { mutableStateOf<DiaryEntry?>(null) }
    val entries = data.entriesOn(date)
    val total = data.totalsOn(date)
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 100.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { ScreenHeading(stringResource(Res.string.diary_title), if (date == today) stringResource(Res.string.today_date, dateLabel(date)) else dateLabel(date)) }
        item { WeekCalendar(data, date, today, selectDate, { datePicker = true }, busy) }
        item {
            AppCard {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(Res.string.calories_amount, formatCalories(total.calories)), style = MaterialTheme.typography.headlineMedium)
                    data.target?.let { Text(stringResource(Res.string.target_calories, formatCalories(it.calories)), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
                data.target?.let { target ->
                    LinearProgressIndicator(progress = { (total.calories / target.calories).toFloat().coerceIn(0f,1f) },
                        modifier = Modifier.fillMaxWidth(), trackColor = MaterialTheme.colorScheme.surfaceContainerHighest, gapSize = 0.dp, drawStopIndicator = {})
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(Res.string.protein_amount, formatGrams(total.protein)), style = MaterialTheme.typography.labelLarge, color = macroColor(ProteinColor))
                    Text(stringResource(Res.string.fat_amount, formatGrams(total.fat)), style = MaterialTheme.typography.labelLarge, color = macroColor(FatColor))
                    Text(stringResource(Res.string.carbs_amount, formatGrams(total.carbs)), style = MaterialTheme.typography.labelLarge, color = macroColor(CarbsColor))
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
                Button(onClick = openAdd, enabled = !busy) { LineIcon(AppIcon.Plus); Spacer(Modifier.width(6.dp)); Text(stringResource(Res.string.add_food)) }
            }
        }
        items(entries, key = { it.id }) { entry ->
            AppCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    FoodEmblem()
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                    TextButton(onClick = { editing = entry }, enabled = !busy) { Text(stringResource(Res.string.edit_portion)) }
                    TextButton(onClick = { deleting = entry }, enabled = !busy, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant)) { Text(stringResource(Res.string.delete)) }
                }
            }
        }
    }
    if (datePicker) CalendarDialog(date, today, { datePicker = false }, { selectDate(it); datePicker = false })
    editing?.let { entry ->
        PortionDialog(entry, calculatePortion, busy, { editing = null }) { grams -> save({ updatePortion(entry.id, grams) }, { editing = null }) }
    }
    deleting?.let { entry ->
        ConfirmDelete(stringResource(Res.string.delete_entry_title), stringResource(Res.string.delete_entry_message, entry.foodName, formatGrams(entry.grams)), busy,
            { deleting = null }, { save({ deleteEntry(entry.id) }, { deleting = null }) })
    }
}

@Composable
private fun WeekCalendar(data: DiarySnapshot, date: LocalDate, today: LocalDate, selectDate: (LocalDate) -> Unit, openCalendar: () -> Unit, busy: Boolean) {
    val start = weekStart(date)
    AppCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { selectDate(date.minus(7,DateTimeUnit.DAY)) }, enabled = !busy) { LineIcon(AppIcon.Back, stringResource(Res.string.previous_week)) }
            TextButton(onClick = openCalendar, enabled = !busy, modifier = Modifier.weight(1f)) {
                Text(monthLabel(date), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.width(7.dp)); LineIcon(AppIcon.Calendar, modifier = Modifier.size(19.dp))
            }
            IconButton(onClick = { selectDate(minOf(date.plus(7,DateTimeUnit.DAY),today)) }, enabled = start.plus(7,DateTimeUnit.DAY) <= today && !busy) { LineIcon(AppIcon.Next, stringResource(Res.string.next_week)) }
        }
        Row(Modifier.fillMaxWidth()) {
            repeat(7) { index ->
                val day = start.plus(index,DateTimeUnit.DAY)
                val selected = day == date
                val dayDescription = dateLabel(day)
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(weekdayLabels()[index], style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextButton(onClick = { selectDate(day) }, enabled = day <= today && !busy,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).semantics(mergeDescendants = true) {
                            contentDescription = dayDescription
                            this.selected = selected
                            if (day > today || busy) disabled()
                        },
                        shape = CircleShape, contentPadding = PaddingValues(0.dp),
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        )) {
                        Column(Modifier.size(36.dp).background(
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape),
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Text(day.day.toString(), style = MaterialTheme.typography.titleMedium)
                            Box(Modifier.size(4.dp).background(
                                if (data.entriesOn(day).isEmpty()) androidx.compose.ui.graphics.Color.Transparent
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
        DatePicker(state = state, showModeToggle = false, title = { Text(stringResource(Res.string.choose_day),Modifier.padding(24.dp)) })
    }
}

@Composable
private fun PortionDialog(entry: DiaryEntry, calculatePortion: CalculatePortionNutritionUseCase, busy: Boolean, dismiss: () -> Unit, confirm: (Double) -> Unit) {
    var grams by remember { mutableStateOf(formatEditableNumber(entry.grams)) }
    var error by remember { mutableStateOf<StringResource?>(null) }
    AlertDialog(onDismissRequest = { if (!busy) dismiss() }, title = { Text(stringResource(Res.string.edit_portion)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(entry.foodName, style = MaterialTheme.typography.titleMedium)
                NumberField(grams,{ grams = it; error = null },stringResource(Res.string.portion_grams),!busy)
                parseDecimalInput(grams)?.takeIf { it > 0 && it <= PortionLimits.MAX_MASS_GRAMS }?.let { NutritionPreview(calculatePortion(entry.per100g, it)) }
                ErrorText(error)
            }
        },
        confirmButton = { TextButton(onClick = {
            val amount = parseDecimalInput(grams)
            if (amount == null || amount <= 0 || amount > PortionLimits.MAX_MASS_GRAMS) error = Res.string.error_portion
            else confirm(amount)
        },enabled = !busy) { Text(stringResource(Res.string.save)) } },
        dismissButton = { TextButton(onClick = dismiss,enabled = !busy) { Text(stringResource(Res.string.cancel)) } })
}
