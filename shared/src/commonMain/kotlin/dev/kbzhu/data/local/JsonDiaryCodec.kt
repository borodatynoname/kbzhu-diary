package dev.kbzhu.data.local

import dev.kbzhu.domain.model.DiarySnapshot
import dev.kbzhu.data.dto.DiaryDocumentDto
import dev.kbzhu.data.dto.DIARY_SCHEMA_VERSION
import dev.kbzhu.data.mapper.toDomain
import dev.kbzhu.data.mapper.toDto
import dev.kbzhu.domain.repository.DiaryRepositoryException
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

internal object JsonDiaryCodec {
    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }

    fun decode(document: String): DiarySnapshot = try {
        val element = json.parseToJsonElement(document)
        // Inspect only the header first: a future version may have an incompatible body.
        val header = json.decodeFromJsonElement(DiaryHeaderDto.serializer(), element)
        if (header.schemaVersion != DIARY_SCHEMA_VERSION) {
            throw DiaryRepositoryException.UnsupportedVersion(header.schemaVersion)
        }
        json.decodeFromJsonElement(DiaryDocumentDto.serializer(), element).toDomain().validated()
    } catch (e: CancellationException) {
        throw e
    } catch (e: DiaryRepositoryException) {
        throw e
    } catch (e: Exception) {
        throw DiaryRepositoryException.CorruptStorage(e)
    }

    fun encode(diary: DiarySnapshot): String = json.encodeToString(diary.toDto())
}

@Serializable
private data class DiaryHeaderDto(val schemaVersion: Int = DIARY_SCHEMA_VERSION)
