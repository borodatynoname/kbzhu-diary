package dev.kbzhu.domain.model

import kotlinx.datetime.LocalDate

data class DiaryEntry(
    val id: String,
    val date: LocalDate,
    val foodName: String,
    val per100g: Nutrition,
    val grams: Double,
) {
    val nutrition: Nutrition get() = per100g.portion(grams)
}
