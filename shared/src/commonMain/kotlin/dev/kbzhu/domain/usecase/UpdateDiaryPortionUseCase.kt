package dev.kbzhu.domain.usecase

import dev.kbzhu.domain.model.DiaryEntry
import dev.kbzhu.domain.repository.DiaryRepository
import dev.kbzhu.domain.validation.validatePortionMass

class UpdateDiaryPortionUseCase(private val repository: DiaryRepository) {
    suspend operator fun invoke(entryId: String, grams: Double): DiaryEntry {
        validatedInput { validatePortionMass(grams) }
        return repository.updatePortion(entryId, grams)
    }
}
