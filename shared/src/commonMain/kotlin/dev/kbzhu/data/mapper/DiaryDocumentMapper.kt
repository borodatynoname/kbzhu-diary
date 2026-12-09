package dev.kbzhu.data.mapper

import dev.kbzhu.domain.model.DiarySnapshot
import dev.kbzhu.domain.model.DiaryEntry
import dev.kbzhu.domain.model.Food
import dev.kbzhu.data.dto.DiaryDocumentDto
import dev.kbzhu.data.dto.DiaryEntryDto
import dev.kbzhu.data.dto.FoodDto
import kotlinx.datetime.LocalDate

internal fun DiaryDocumentDto.toDomain() = DiarySnapshot(
    profile = profile?.toDomain(),
    manualTarget = manualTarget?.toDomain(),
    foods = foods.map { Food(it.id, it.name, it.per100g.toDomain()) },
    entries = entries.map { DiaryEntry(it.id, LocalDate.parse(it.date), it.foodName, it.per100g.toDomain(), it.grams) },
)

internal fun DiarySnapshot.toDto() = DiaryDocumentDto(
    profile = profile?.toDto(),
    manualTarget = manualTarget?.toDto(),
    foods = foods.map { FoodDto(it.id, it.name, it.per100g.toDto()) },
    entries = entries.map { DiaryEntryDto(it.id, it.date.toString(), it.foodName, it.per100g.toDto(), it.grams) },
)
