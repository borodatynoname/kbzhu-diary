package dev.kbzhu

import dev.kbzhu.data.local.LocalStorage
import dev.kbzhu.data.repository.LocalDiaryRepositoryLoader
import dev.kbzhu.domain.model.DiarySnapshot
import dev.kbzhu.domain.model.Nutrition
import dev.kbzhu.domain.repository.DiaryRepositoryLoader
import dev.kbzhu.domain.repository.DiaryRepositoryException
import dev.kbzhu.fakes.InMemoryDiaryRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertFailsWith

@OptIn(ExperimentalCoroutinesApi::class)
class DiaryRepositoryContractTest {
    @Test fun domainConsumersCanLoadObserveAndMutateRealOrStorageFreeRepositories() = runTest {
        val storage = object : LocalStorage {
            var content: String? = null
            override suspend fun read() = content
            override suspend fun write(value: String) { content = value }
        }
        val loaders = listOf(
            LocalDiaryRepositoryLoader(storage),
            DiaryRepositoryLoader { InMemoryDiaryRepository() },
        )
        for (loader in loaders) {
            val repo = loader.load()
            val observed = mutableListOf<DiarySnapshot>()
            val observer = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                repo.data.collect { observed += it }
            }
            assertEquals(DiarySnapshot(), observed.single())
            val label = Nutrition(200.0, 10.0, 5.0, 20.0)
            val food = repo.saveFood(name = " Oats ", nutrition = label)
            assertFalse(food.id.isBlank())
            assertEquals(food, repo.data.value.foods.single())
            val other = repo.saveFood(name = "Other", nutrition = Nutrition.Zero)
            assertNotEquals(food.id, other.id)
            val date = LocalDate(2026, 12, 5)
            val entry = repo.addEntry(food.id, date, 37.54321)
            assertEquals(entry, repo.data.value.entries.single())
            assertEquals(75.08642, entry.nutrition.calories, 1e-12)
            assertEquals(food.id, repo.saveFood(food.id, "Edited", Nutrition.Zero).id)
            repo.deleteFood(food.id)
            val updated = repo.updatePortion(entry.id, 50.0)
            assertEquals(entry.id, updated.id)
            assertEquals("Oats", updated.foodName)
            assertEquals(100.0, updated.nutrition.calories)
            repo.saveGoals(null, Nutrition(1900.0, 100.0, 60.0, 240.0))
            repo.deleteEntry(entry.id)
            assertEquals(emptyList(), repo.data.value.entries)
            assertEquals(repo.data.value, observed.last())
            val beforeInvalidChange = repo.data.value
            assertFailsWith<DiaryRepositoryException.InvalidInput> { repo.saveFood(name = " ", nutrition = label) }
            assertFailsWith<DiaryRepositoryException.NotFound> { repo.updatePortion("missing", 50.0) }
            assertEquals(beforeInvalidChange, repo.data.value)
            observer.cancel()
        }
    }
}
