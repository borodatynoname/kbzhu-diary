package dev.kbzhu

import dev.kbzhu.domain.model.*
import dev.kbzhu.domain.repository.*
import dev.kbzhu.domain.usecase.*
import dev.kbzhu.fakes.InMemoryDiaryRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.*

class FoodUseCaseTest {
    private val label = Nutrition(200.0, 10.0, 5.0, 20.0)

    @Test fun createReturnsIdentityAndEditDeletePreserveHistoricalSnapshots() = runTest {
        val repo = InMemoryDiaryRepository()
        val save = SaveFoodUseCase(repo)
        val food = save(name = " Oats ", nutrition = label)
        assertEquals("Oats", food.name)
        assertEquals(listOf(food), repo.data.value.foods)
        assertTrue(repo.data.value.entries.isEmpty())
        val entry = repo.addEntry(food.id, LocalDate(2026, 12, 10), 37.54321)
        val edited = save(food.id, "Edited oats", Nutrition.Zero)
        assertEquals(food.id, edited.id)
        assertEquals(listOf(edited), repo.data.value.foods)
        assertEquals(listOf(entry), repo.data.value.entries)
        DeleteFoodUseCase(repo)(food.id)
        assertTrue(repo.data.value.foods.isEmpty())
        assertEquals(listOf(entry), repo.data.value.entries)
        assertEquals(75.08642, entry.nutrition.calories, 1e-12)
    }

    @Test fun invalidFoodNeverReachesTheRepository() = runTest {
        val backing = InMemoryDiaryRepository()
        var calls = 0
        val repo = object : DiaryRepository by backing {
            override suspend fun saveFood(id: String?, name: String, nutrition: Nutrition): Food {
                calls++
                return backing.saveFood(id, name, nutrition)
            }
        }
        val save = SaveFoodUseCase(repo)
        for ((name, nutrition) in listOf(" " to label, "x".repeat(81) to label,
            "Too much energy" to Nutrition(1000.001, 1.0, 1.0, 1.0),
            "Too many macros" to Nutrition(200.0, 50.0, 50.0, 1.0))) {
            assertFailsWith<DiaryRepositoryException.InvalidInput> { save(name = name, nutrition = nutrition) }
        }
        assertEquals(0, calls)
        assertEquals(DiarySnapshot(), repo.data.value)
    }

    @Test fun failedCreationHasNoHiddenRetryAndExplicitRetryCreatesOneFood() = runTest {
        val backing = InMemoryDiaryRepository()
        var calls = 0
        val failure = DiaryRepositoryException.WriteFailure(IllegalStateException("Full"))
        val repo = object : DiaryRepository by backing {
            override suspend fun saveFood(id: String?, name: String, nutrition: Nutrition): Food {
                if (++calls == 1) throw failure
                return backing.saveFood(id, name, nutrition)
            }
        }
        val save = SaveFoodUseCase(repo)
        assertSame(failure, assertFailsWith<DiaryRepositoryException.WriteFailure> { save(name = "Oats", nutrition = label) })
        assertEquals(1, calls)
        assertTrue(repo.data.value.foods.isEmpty())
        val saved = save(name = "Oats", nutrition = label)
        assertEquals(2, calls)
        assertEquals(listOf(saved), repo.data.value.foods)
    }

    @Test fun missingFoodAndCancellationPropagateWithoutChangingState() = runTest {
        val backing = InMemoryDiaryRepository()
        assertFailsWith<DiaryRepositoryException.NotFound> { SaveFoodUseCase(backing)("missing", "Oats", label) }
        assertFailsWith<DiaryRepositoryException.NotFound> { DeleteFoodUseCase(backing)("missing") }
        val cancellation = CancellationException("Cancelled")
        val repo = object : DiaryRepository by backing {
            override suspend fun saveFood(id: String?, name: String, nutrition: Nutrition): Food = throw cancellation
            override suspend fun deleteFood(id: String) = throw cancellation
        }
        assertSame(cancellation, assertFailsWith<CancellationException> { SaveFoodUseCase(repo)(name = "Oats", nutrition = label) })
        assertSame(cancellation, assertFailsWith<CancellationException> { DeleteFoodUseCase(repo)("food") })
        assertEquals(DiarySnapshot(), repo.data.value)
    }
}
