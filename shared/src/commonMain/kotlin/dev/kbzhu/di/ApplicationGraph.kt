package dev.kbzhu.di

import dev.kbzhu.data.local.LocalStorage
import dev.kbzhu.data.time.SystemDateSource
import dev.kbzhu.domain.repository.DiaryRepository
import dev.kbzhu.domain.time.DateSource
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import org.koin.dsl.koinApplication
import org.koin.core.scope.Scope

/** Owned by Android Application / the iOS process, never by a composable or controller. */
class ApplicationGraph(
    storage: LocalStorage,
    dateSource: DateSource = SystemDateSource(),
    workerDispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    internal val container = koinApplication {
        modules(applicationModule(storage, dateSource, workerDispatcher), diaryModule())
    }

    /** The async loader creates this scope before returning a successful repository. */
    internal fun diaryScope(repository: DiaryRepository): Scope = container.koin.getScope(DIARY_SCOPE_ID).also {
        check(it.get<DiaryRepository>() === repository) { "Repository belongs to another application graph" }
    }

    /** Explicit teardown for graph owners/tests. Never close on Activity/controller disposal. */
    fun close() = container.close()
}
