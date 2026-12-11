package dev.kbzhu.domain.usecase

import dev.kbzhu.domain.repository.DiaryRepository

class DeleteFoodUseCase(private val repository: DiaryRepository) {
    suspend operator fun invoke(foodId: String) = repository.deleteFood(foodId)
}
