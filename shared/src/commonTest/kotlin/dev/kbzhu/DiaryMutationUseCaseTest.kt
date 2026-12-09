package dev.kbzhu

import dev.kbzhu.domain.model.*
import dev.kbzhu.domain.repository.*
import dev.kbzhu.domain.usecase.*
import dev.kbzhu.fakes.InMemoryDiaryRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.*

class DiaryMutationUseCaseTest {
    private val today = LocalDate(2026, 12, 10)
    private val yesterday = LocalDate(2026, 12, 9)
    private val label = Nutrition(200.0, 10.0, 5.0, 20.0)

    @Test fun exactPortionsAndHistoricalSnapshotsStayIndependentAcrossDays() = runTest {
        val repo = InMemoryDiaryRepository()
        val food = SaveFoodUseCase(repo)(name = "Oats", nutrition = label)
        val add = AddDiaryEntryUseCase(repo)
        val current = add(food.id, today, 37.54321)
        val past = add(food.id, yesterday, 100.0)
        assertEquals(37.54321, current.grams)
        assertEquals(75.08642, current.nutrition.calories, 1e-12)
        SaveFoodUseCase(repo)(food.id, "Changed", Nutrition.Zero)
        DeleteFoodUseCase(repo)(food.id)
        val updated = UpdateDiaryPortionUseCase(repo)(current.id, 50.123456789)
        assertEquals(current.id, updated.id)
        assertEquals(today, updated.date)
        assertEquals("Oats", updated.foodName)
        assertEquals(label, updated.per100g)
        assertEquals(50.123456789, updated.grams)
        assertEquals(100.246913578, updated.nutrition.calories, 1e-12)
        assertEquals(listOf(past), repo.data.value.entriesOn(yesterday))
        DeleteDiaryEntryUseCase(repo)(current.id)
        assertEquals(Nutrition.Zero, repo.data.value.totalsOn(today))
        assertEquals(listOf(past), repo.data.value.entries)
    }

    @Test fun invalidMassDoesNotReachPersistenceAndUpperBoundIsAccepted() = runTest {
        val backing = InMemoryDiaryRepository()
        val food = SaveFoodUseCase(backing)(name = "Oats", nutrition = label)
        val entry = backing.addEntry(food.id, today, 100.0)
        val before = backing.data.value
        var calls = 0
        val repo = object : DiaryRepository by backing {
            override suspend fun addEntry(foodId: String, date: LocalDate, grams: Double): DiaryEntry {
                calls++
                return backing.addEntry(foodId, date, grams)
            }
            override suspend fun updatePortion(entryId: String, grams: Double): DiaryEntry {
                calls++
                return backing.updatePortion(entryId, grams)
            }
        }
        for (grams in listOf(0.0, -0.01, 5000.0001, Double.NaN, Double.POSITIVE_INFINITY)) {
            assertFailsWith<DiaryRepositoryException.InvalidInput> { AddDiaryEntryUseCase(repo)(food.id, today, grams) }
            assertFailsWith<DiaryRepositoryException.InvalidInput> { UpdateDiaryPortionUseCase(repo)(entry.id, grams) }
        }
        assertEquals(0, calls)
        assertEquals(before, repo.data.value)
        assertEquals(5000.0, AddDiaryEntryUseCase(repo)(food.id, today, 5000.0).grams)
        assertEquals(5000.0, UpdateDiaryPortionUseCase(repo)(entry.id, 5000.0).grams)
    }

    @Test fun failedEntryCanBeRetriedUsingTheAlreadySavedFoodIdentity() = runTest {
        val backing = InMemoryDiaryRepository()
        var foodSaves = 0
        var entrySaves = 0
        val failure = DiaryRepositoryException.WriteFailure(IllegalStateException("Full"))
        val repo = object : DiaryRepository by backing {
            override suspend fun saveFood(id: String?, name: String, nutrition: Nutrition): Food {
                foodSaves++
                return backing.saveFood(id, name, nutrition)
            }
            override suspend fun addEntry(foodId: String, date: LocalDate, grams: Double): DiaryEntry {
                if (++entrySaves == 1) throw failure
                return backing.addEntry(foodId, date, grams)
            }
        }
        val food = SaveFoodUseCase(repo)(name = "Oats", nutrition = label)
        val add = AddDiaryEntryUseCase(repo)
        assertSame(failure, assertFailsWith<DiaryRepositoryException.WriteFailure> { add(food.id, yesterday, 37.5) })
        assertEquals(1, entrySaves)
        assertTrue(repo.data.value.entries.isEmpty())
        val entry = add(food.id, yesterday, 37.5)
        assertEquals(1, foodSaves)
        assertEquals(listOf(food), repo.data.value.foods)
        assertEquals(listOf(entry), repo.data.value.entriesOn(yesterday))
        assertTrue(repo.data.value.entriesOn(today).isEmpty())
    }

    @Test fun missingEntitiesAndCancellationAreNotSwallowedOrRetried() = runTest {
        val backing = InMemoryDiaryRepository()
        assertFailsWith<DiaryRepositoryException.NotFound> { AddDiaryEntryUseCase(backing)("missing", today, 10.0) }
        assertFailsWith<DiaryRepositoryException.NotFound> { UpdateDiaryPortionUseCase(backing)("missing", 10.0) }
        assertFailsWith<DiaryRepositoryException.NotFound> { DeleteDiaryEntryUseCase(backing)("missing") }
        val cancellation = CancellationException("Cancelled")
        val repo = object : DiaryRepository by backing {
            override suspend fun addEntry(foodId: String, date: LocalDate, grams: Double): DiaryEntry = throw cancellation
            override suspend fun updatePortion(entryId: String, grams: Double): DiaryEntry = throw cancellation
            override suspend fun deleteEntry(entryId: String) = throw cancellation
        }
        assertSame(cancellation, assertFailsWith<CancellationException> { AddDiaryEntryUseCase(repo)("food", today, 10.0) })
        assertSame(cancellation, assertFailsWith<CancellationException> { UpdateDiaryPortionUseCase(repo)("entry", 10.0) })
        assertSame(cancellation, assertFailsWith<CancellationException> { DeleteDiaryEntryUseCase(repo)("entry") })
        assertEquals(DiarySnapshot(), repo.data.value)
    }
}
