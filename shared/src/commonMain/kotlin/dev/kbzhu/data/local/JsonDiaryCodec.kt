package dev.kbzhu.data.local

import dev.kbzhu.domain.model.DiarySnapshot
import dev.kbzhu.data.dto.DiaryDocumentDto
import dev.kbzhu.data.dto.DIARY_SCHEMA_VERSION
import dev.kbzhu.data.mapper.toDomain
import dev.kbzhu.data.mapper.toDto
import kotlinx.serialization.json.Json

internal object JsonDiaryCodec {
    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }

    fun decode(document: String): DiarySnapshot {
        val dto = json.decodeFromString<DiaryDocumentDto>(document)
        require(dto.schemaVersion == DIARY_SCHEMA_VERSION) { "Unsupported storage version" }
        return dto.toDomain().validated()
    }
    fun encode(diary: DiarySnapshot): String = json.encodeToString(diary.toDto())
}
