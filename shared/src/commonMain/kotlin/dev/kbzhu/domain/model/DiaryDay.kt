package dev.kbzhu.domain.model

import kotlinx.datetime.LocalDate

/** A coherent projection of one diary snapshot and the selected date. */
data class DiaryDay(
    val date: LocalDate,
    val entries: List<DiaryEntry>,
    val total: Nutrition,
    val target: Nutrition?,
)
