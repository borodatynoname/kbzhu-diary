package dev.kbzhu.domain.usecase

import dev.kbzhu.domain.model.DiarySnapshot
import dev.kbzhu.domain.repository.DiaryRepository
import kotlinx.coroutines.flow.StateFlow

/** Observation never initializes storage or launches a background scope. */
class ObserveDiaryUseCase(private val repository: DiaryRepository) {
    operator fun invoke(): StateFlow<DiarySnapshot> = repository.data
}
