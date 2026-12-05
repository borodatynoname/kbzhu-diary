package dev.kbzhu.ui

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.number

private val months = listOf("январь", "февраль", "март", "апрель", "май", "июнь", "июль", "август", "сентябрь", "октябрь", "ноябрь", "декабрь")
private val monthDays = listOf("января", "февраля", "марта", "апреля", "мая", "июня", "июля", "августа", "сентября", "октября", "ноября", "декабря")
internal val weekdayLabels = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
internal fun dateLabel(date: LocalDate): String = "${date.day} ${monthDays[date.month.number - 1]} ${date.year} г."
internal fun monthLabel(date: LocalDate): String = months[date.month.number - 1].replaceFirstChar { it.uppercase() } + " ${date.year}"
internal fun weekStart(date: LocalDate): LocalDate = date.minus(date.dayOfWeek.ordinal, DateTimeUnit.DAY)
