package dev.kbzhu.domain.usecase

import dev.kbzhu.domain.repository.DiaryRepository
import dev.kbzhu.domain.repository.DiaryRepositoryLoader

/** The application owner retains the loaded repository; invoke again only to retry a failed load. */
class LoadDiaryUseCase(private val loader: DiaryRepositoryLoader) {
    suspend operator fun invoke(): DiaryRepository = loader.load()
}
