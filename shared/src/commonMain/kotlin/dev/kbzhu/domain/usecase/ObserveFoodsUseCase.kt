package dev.kbzhu.domain.usecase

import dev.kbzhu.domain.model.Food
import dev.kbzhu.domain.repository.DiaryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** Cold projection; its subscription lives only as long as the consumer collects it. */
class ObserveFoodsUseCase(private val repository: DiaryRepository) {
    operator fun invoke(): Flow<List<Food>> = repository.data.map { it.foods }.distinctUntilChanged()
}
