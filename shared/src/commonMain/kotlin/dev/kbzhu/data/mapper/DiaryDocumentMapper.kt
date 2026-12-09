package dev.kbzhu.data.mapper

import dev.kbzhu.data.DiaryData
import dev.kbzhu.data.DiaryEntry
import dev.kbzhu.data.Food
import dev.kbzhu.data.dto.DiaryDocumentDto
import dev.kbzhu.data.dto.DiaryEntryDto
import dev.kbzhu.data.dto.FoodDto

internal fun DiaryDocumentDto.toDomain() = DiaryData(
    schemaVersion = schemaVersion,
    profile = profile?.toDomain(),
    manualTarget = manualTarget?.toDomain(),
    foods = foods.map { Food(it.id, it.name, it.per100g.toDomain()) },
    entries = entries.map { DiaryEntry(it.id, it.date, it.foodName, it.per100g.toDomain(), it.grams) },
)

internal fun DiaryData.toDto() = DiaryDocumentDto(
    schemaVersion = schemaVersion,
    profile = profile?.toDto(),
    manualTarget = manualTarget?.toDto(),
    foods = foods.map { FoodDto(it.id, it.name, it.per100g.toDto()) },
    entries = entries.map { DiaryEntryDto(it.id, it.date, it.foodName, it.per100g.toDto(), it.grams) },
)
