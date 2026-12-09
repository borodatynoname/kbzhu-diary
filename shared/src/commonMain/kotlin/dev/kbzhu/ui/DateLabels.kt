package dev.kbzhu.ui

import androidx.compose.runtime.Composable
import dev.kbzhu.resources.*
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.number
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun weekdayLabels(): List<String> = stringArrayResource(Res.array.weekdays)

@Composable
internal fun dateLabel(date: LocalDate): String = stringResource(
    Res.string.date_label, date.day,
    stringArrayResource(Res.array.month_days)[date.month.number - 1], date.year,
)

@Composable
internal fun monthLabel(date: LocalDate): String = stringResource(
    Res.string.month_label, stringArrayResource(Res.array.months)[date.month.number - 1], date.year,
)

internal fun weekStart(date: LocalDate): LocalDate = date.minus(date.dayOfWeek.ordinal, DateTimeUnit.DAY)
