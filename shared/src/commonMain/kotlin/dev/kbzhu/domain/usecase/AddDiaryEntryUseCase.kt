package dev.kbzhu.domain.usecase

import dev.kbzhu.domain.model.DiaryEntry
import dev.kbzhu.domain.repository.DiaryRepository
import dev.kbzhu.domain.validation.validatePortionMass
import kotlinx.datetime.LocalDate

/** Adds a portion of an existing food; never creates or edits the food itself. */
class AddDiaryEntryUseCase(private val repository: DiaryRepository) {
    suspend operator fun invoke(foodId: String, date: LocalDate, grams: Double): DiaryEntry {
        validatedInput { validatePortionMass(grams) }
        return repository.addEntry(foodId, date, grams)
    }
}
