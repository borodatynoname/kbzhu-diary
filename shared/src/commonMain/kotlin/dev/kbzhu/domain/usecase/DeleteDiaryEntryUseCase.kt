package dev.kbzhu.domain.usecase

import dev.kbzhu.domain.repository.DiaryRepository

class DeleteDiaryEntryUseCase(private val repository: DiaryRepository) {
    suspend operator fun invoke(entryId: String) = repository.deleteEntry(entryId)
}
