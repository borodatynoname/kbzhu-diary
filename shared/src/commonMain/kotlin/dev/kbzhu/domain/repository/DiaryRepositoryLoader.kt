package dev.kbzhu.domain.repository

/** Explicit asynchronous initialization. A failed load may be retried without writing an empty diary. */
fun interface DiaryRepositoryLoader {
    suspend fun load(): DiaryRepository
}
