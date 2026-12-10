package dev.kbzhu

import dev.kbzhu.data.local.LocalStorage
import dev.kbzhu.data.time.SystemDateSource
import dev.kbzhu.di.ApplicationGraph
import dev.kbzhu.domain.repository.DiaryRepository
import dev.kbzhu.domain.repository.DiaryRepositoryException
import dev.kbzhu.domain.time.DateSource
import dev.kbzhu.domain.usecase.*
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.test.*

private class GraphStorage(var content: String? = null) : LocalStorage {
    var reads = 0
    var writes = 0
    override suspend fun read(): String? { reads++; return content }
    override suspend fun write(value: String) { writes++; content = value }
}

class ApplicationGraphTest {
    @Test fun graphConstructionAndDependencyResolutionDoNotReadStorage() = runTest {
        val storage = GraphStorage()
        val date = LocalDate(2026, 12, 10)
        val source = DateSource { date }
        val graph = ApplicationGraph(storage, source, StandardTestDispatcher(testScheduler))
        try {
            val load = graph.container.koin.get<LoadDiaryUseCase>()
            assertSame(source, graph.container.koin.get<DateSource>())
            assertEquals(0, storage.reads)
            assertEquals(0, storage.writes)
            val repository = load()
            val scope = graph.diaryScope(repository)
            assertSame(repository, scope.get<DiaryRepository>())
            assertSame(repository.data, scope.get<ObserveDiaryUseCase>()().also { assertNotNull(it) })
            listOf(
                scope.get<ObserveFoodsUseCase>(), scope.get<ObserveDiaryDayUseCase>(),
                scope.get<SaveFoodUseCase>(), scope.get<DeleteFoodUseCase>(),
                scope.get<AddDiaryEntryUseCase>(), scope.get<UpdateDiaryPortionUseCase>(),
                scope.get<DeleteDiaryEntryUseCase>(), scope.get<CalculateDailyNutritionUseCase>(),
                scope.get<CalculatePortionNutritionUseCase>(), scope.get<SaveNutritionGoalsUseCase>(),
            ).forEach { assertNotNull(it) }
            assertEquals(1, storage.reads)
            assertEquals(0, storage.writes)
        } finally { graph.close() }
    }

    @Test fun repeatedAndConcurrentRootsShareOneLoadedRepositoryAndScope() = runTest {
        val storage = GraphStorage()
        val graph = ApplicationGraph(storage, workerDispatcher = StandardTestDispatcher(testScheduler))
        try {
            val repositories = (1..10).map { async { graph.container.koin.get<LoadDiaryUseCase>()() } }.awaitAll()
            val first = repositories.first()
            repositories.forEach { assertSame(first, it) }
            val scope = graph.diaryScope(first)
            repositories.forEach { assertSame(scope, graph.diaryScope(it)) }
            val food = scope.get<SaveFoodUseCase>()(name = "Oats", nutrition = dev.kbzhu.domain.model.Nutrition.Zero)
            storage.content = "corrupt on disk"
            val secondRootRepository = graph.container.koin.get<LoadDiaryUseCase>()()
            assertSame(first, secondRootRepository)
            assertEquals(listOf(food), secondRootRepository.data.value.foods)
            assertEquals(1, storage.reads)
            assertEquals(1, storage.writes)
        } finally { graph.close() }
    }

    @Test fun failedLoadsCanRetryAndDoNotCreateAnEditableEmptySession() = runTest {
        val storage = GraphStorage("broken json")
        val graph = ApplicationGraph(storage, workerDispatcher = StandardTestDispatcher(testScheduler))
        try {
            val load = graph.container.koin.get<LoadDiaryUseCase>()
            assertFailsWith<DiaryRepositoryException.CorruptStorage> { load() }
            storage.content = "{}"
            val repository = load()
            assertSame(repository, load())
            assertEquals(2, storage.reads)
            assertEquals(0, storage.writes)
        } finally { graph.close() }
    }

    @Test fun isolatedOwnersDoNotShareDefinitionsOrRepositories() = runTest {
        val firstStorage = GraphStorage()
        val secondStorage = GraphStorage()
        val dispatcher = StandardTestDispatcher(testScheduler)
        val first = ApplicationGraph(firstStorage, workerDispatcher = dispatcher)
        val second = ApplicationGraph(secondStorage, workerDispatcher = dispatcher)
        try {
            val a = first.container.koin.get<LoadDiaryUseCase>()()
            val b = second.container.koin.get<LoadDiaryUseCase>()()
            assertNotSame(a, b)
            assertNotSame(first.diaryScope(a), second.diaryScope(b))
            assertFails { second.diaryScope(a) }
            assertEquals(1, firstStorage.reads)
            assertEquals(1, secondStorage.reads)
        } finally { first.close(); second.close() }
    }

    @Test fun systemDateSourceRechecksTheTimeZoneOnEveryRead() {
        val clock = object : Clock { override fun now() = Instant.parse("2026-12-10T00:30:00Z") }
        var zone = TimeZone.of("UTC")
        val source = SystemDateSource(clock) { zone }
        assertEquals(LocalDate(2026, 12, 10), source.today())
        zone = TimeZone.of("America/Los_Angeles")
        assertEquals(LocalDate(2026, 12, 9), source.today())
    }
}
