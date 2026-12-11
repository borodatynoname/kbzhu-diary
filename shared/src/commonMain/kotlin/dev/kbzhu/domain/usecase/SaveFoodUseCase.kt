package dev.kbzhu.domain.usecase

import dev.kbzhu.domain.model.Food
import dev.kbzhu.domain.model.Nutrition
import dev.kbzhu.domain.repository.DiaryRepository
import dev.kbzhu.domain.validation.validateFoodName

/** Null id creates a reusable food; an existing id edits it without changing historical entries. */
class SaveFoodUseCase(private val repository: DiaryRepository) {
    suspend operator fun invoke(id: String? = null, name: String, nutrition: Nutrition): Food {
        val cleanName = name.trim()
        validatedInput {
            validateFoodName(cleanName)
            nutrition.validateFood()
        }
        // No automatic retry: a new identity is returned only after the commit succeeds.
        return repository.saveFood(id, cleanName, nutrition)
    }
}
