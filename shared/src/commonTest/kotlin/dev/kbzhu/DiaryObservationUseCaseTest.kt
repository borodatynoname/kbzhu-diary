package dev.kbzhu

import dev.kbzhu.domain.model.*
import dev.kbzhu.domain.repository.*
import dev.kbzhu.domain.usecase.*
import dev.kbzhu.fakes.InMemoryDiaryRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class DiaryObservationUseCaseTest {
    private val today = LocalDate(2026, 12, 10)
    private val yesterday = LocalDate(2026, 12, 9)
    private val label = Nutrition(200.0, 10.0, 5.0, 20.0)

    @Test fun loadIsExplicitAndCanBeRetriedWithoutSubstitutingAnEmptyDiary() = runTest {
        val repo = InMemoryDiaryRepository()
        var attempts = 0
        val failure = DiaryRepositoryException.ReadFailure(IllegalStateException("Unavailable"))
        val load = LoadDiaryUseCase { if (++attempts == 1) throw failure else repo }
        assertEquals(0, attempts)
        assertSame(failure, assertFailsWith<DiaryRepositoryException.ReadFailure> { load() })
        assertSame(repo, load())
        val diary = ObserveDiaryUseCase(repo)()
        repo.saveFood(name = "Oats", nutrition = label)
        assertEquals("Oats", diary.value.foods.single().name)
        assertEquals(2, attempts)
    }

    @Test fun loadCancellationPropagates() = runTest {
        val cancellation = CancellationException("Cancelled")
        assertSame(cancellation, assertFailsWith<CancellationException> { LoadDiaryUseCase { throw cancellation }() })
    }

    @Test fun dayProjectionTracksSelectionEntriesAndTargetsWithoutMixingDays() = runTest {
        val repo = InMemoryDiaryRepository()
        val dates = MutableStateFlow(today)
        val observed = mutableListOf<DiaryDay>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            ObserveDiaryDayUseCase(repo)(dates).collect { observed += it }
        }
        runCurrent()
        assertEquals(DiaryDay(today, emptyList(), Nutrition.Zero, null), observed.single())
        val food = repo.saveFood(name = "Oats", nutrition = label)
        val entry = repo.addEntry(food.id, today, 37.54321)
        runCurrent()
        assertEquals(listOf(entry), observed.last().entries)
        assertEquals(75.08642, observed.last().total.calories, 1e-12)
        val emissions = observed.size
        val oldEntry = repo.addEntry(food.id, yesterday, 100.0)
        runCurrent()
        assertEquals(emissions, observed.size)
        dates.value = yesterday
        runCurrent()
        assertEquals(yesterday, observed.last().date)
        assertEquals(listOf(oldEntry), observed.last().entries)
        assertEquals(200.0, observed.last().total.calories)
        val target = Nutrition(1900.0, 100.0, 60.0, 240.0)
        repo.saveGoals(null, target)
        runCurrent()
        assertEquals(target, observed.last().target)
        dates.value = today
        runCurrent()
        assertEquals(listOf(entry), observed.last().entries)
        assertEquals(target, observed.last().target)
    }

    @Test fun foodProjectionIgnoresGoalChangesAndUsesTheConsumersSubscriptionLifetime() = runTest {
        val state = MutableStateFlow(DiarySnapshot())
        val repo = object : DiaryRepository by InMemoryDiaryRepository() { override val data = state }
        val foods = ObserveFoodsUseCase(repo)()
        val days = ObserveDiaryDayUseCase(repo)(MutableStateFlow(today))
        assertEquals(0, state.subscriptionCount.value)
        val observed = mutableListOf<List<Food>>()
        val observer = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            foods.collect { observed += it }
        }
        val dayObserver = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { days.collect {} }
        runCurrent()
        assertEquals(2, state.subscriptionCount.value)
        assertEquals(listOf(emptyList()), observed)
        state.value = state.value.copy(manualTarget = Nutrition(1900.0, 100.0, 60.0, 240.0))
        runCurrent()
        assertEquals(1, observed.size)
        val food = Food("test-food", "Oats", label)
        state.value = state.value.copy(foods = listOf(food))
        runCurrent()
        assertEquals(listOf(food), observed.last())
        observer.cancelAndJoin()
        dayObserver.cancelAndJoin()
        assertEquals(0, state.subscriptionCount.value)
    }
}
