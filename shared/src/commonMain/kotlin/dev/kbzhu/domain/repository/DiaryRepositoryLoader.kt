package dev.kbzhu.domain.repository

/**
 * Explicit asynchronous initialization; construction performs no storage I/O.
 * Loading throws [DiaryRepositoryException] or propagates cancellation. Retry by calling
 * load again; unreadable, corrupt or unsupported documents must never be replaced with defaults.
 */
fun interface DiaryRepositoryLoader {
    suspend fun load(): DiaryRepository
}
