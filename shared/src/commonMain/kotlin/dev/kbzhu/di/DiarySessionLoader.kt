package dev.kbzhu.di

import dev.kbzhu.domain.repository.DiaryRepository
import dev.kbzhu.domain.repository.DiaryRepositoryLoader
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.koin.core.Koin
import org.koin.core.scope.Scope

/** Composition-root lifetime policy: no I/O until load, one successful session per application. */
internal class DiarySessionLoader(private val delegate: DiaryRepositoryLoader, private val koin: Koin) : DiaryRepositoryLoader {
    private val mutex = Mutex()
    private var loadedScope: Scope? = null

    override suspend fun load(): DiaryRepository = mutex.withLock {
        loadedScope?.let { return@withLock it.get<DiaryRepository>() }
        val repository = delegate.load() // Failures/cancellation are not cached or translated to empty data.
        loadedScope = koin.createScope<LoadedDiaryScope>(DIARY_SCOPE_ID, source = repository)
        repository
    }
}
