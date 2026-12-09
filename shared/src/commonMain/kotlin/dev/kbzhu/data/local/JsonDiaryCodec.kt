package dev.kbzhu.data.local

import dev.kbzhu.data.DiaryData
import dev.kbzhu.data.dto.DiaryDocumentDto
import dev.kbzhu.data.mapper.toDomain
import dev.kbzhu.data.mapper.toDto
import kotlinx.serialization.json.Json

internal object JsonDiaryCodec {
    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }

    fun decode(document: String): DiaryData = json.decodeFromString<DiaryDocumentDto>(document).toDomain().validated()
    fun encode(diary: DiaryData): String = json.encodeToString(diary.toDto())
}
