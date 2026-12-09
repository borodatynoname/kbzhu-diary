package dev.kbzhu.data.repository

import dev.kbzhu.data.local.LocalStorage
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import dev.kbzhu.domain.repository.DiaryRepository
import dev.kbzhu.domain.repository.DiaryRepositoryLoader

class LocalDiaryRepositoryLoader(
    private val storage: LocalStorage,
    private val workerDispatcher: CoroutineDispatcher = Dispatchers.Default,
) : DiaryRepositoryLoader {
    override suspend fun load(): DiaryRepository = LocalDiaryRepository.open(storage, workerDispatcher)
}
