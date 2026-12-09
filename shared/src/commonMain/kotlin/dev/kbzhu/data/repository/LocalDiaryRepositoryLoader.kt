package dev.kbzhu.data.repository

import dev.kbzhu.data.local.LocalStorage
import dev.kbzhu.domain.repository.DiaryRepository
import dev.kbzhu.domain.repository.DiaryRepositoryLoader

class LocalDiaryRepositoryLoader(private val storage: LocalStorage) : DiaryRepositoryLoader {
    override suspend fun load(): DiaryRepository = LocalDiaryRepository.open(storage)
}
