package dev.kbzhu

import dev.kbzhu.domain.repository.DiaryRepositoryException
import dev.kbzhu.domain.calculation.estimateTarget
import dev.kbzhu.domain.model.ActivityLevel
import dev.kbzhu.domain.model.Nutrition
import dev.kbzhu.domain.model.Sex
import dev.kbzhu.domain.model.UserProfile
import dev.kbzhu.domain.model.WeightGoal

import dev.kbzhu.data.repository.LocalDiaryRepository
import dev.kbzhu.data.local.LocalStorage
import dev.kbzhu.domain.model.Food
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.*

private class MemoryStorage(var content: String? = null) : LocalStorage {
    var failWrite = false
    override suspend fun read() = content
    override suspend fun write(value: String) {
        check(!failWrite) { "Disk full" }
        content = value
    }
}

class DiaryRepositoryTest {
    private val today = LocalDate(2026, 12, 5)
    private val yesterday = LocalDate(2026, 12, 4)
    private val label = Nutrition(200.0, 10.0, 5.0, 20.0)

    @Test fun savesAndRestoresGoalsFoodsAndEntries() = runTest {
        val storage = MemoryStorage()
        val repo = LocalDiaryRepository.open(storage)
        val profile = UserProfile(30, Sex.Male, 180.0, 80.0, ActivityLevel.Light, WeightGoal.Maintain)
        val manual = Nutrition(2300.0, 100.0, 80.0, 270.0)
        repo.saveGoals(profile, manual)
        repo.saveFood(name = " Овсянка ", nutrition = label)
        repo.addEntry(repo.data.value.foods.single().id, today, 50.0)
        val restored = LocalDiaryRepository.open(storage)
        assertEquals(repo.data.value, restored.data.value)
        assertEquals(manual, restored.data.value.target)
        assertEquals(100.0, restored.data.value.totalsOn(today).calories)
        assertEquals("Овсянка", restored.data.value.foods.single().name)
        repo.saveGoals(profile, null)
        assertEquals(estimateTarget(profile), repo.data.value.target)
    }

    @Test fun editsAndDeletesPreserveHistoryAndOtherDays() = runTest {
        val repo = LocalDiaryRepository.open(MemoryStorage())
        repo.saveFood(name = "Овсянка", nutrition = label)
        val foodId = repo.data.value.foods.single().id
        repo.addEntry(foodId, today, 50.0)
        repo.addEntry(foodId, yesterday, 100.0)
        val entry = repo.data.value.entriesOn(today).single()
        repo.saveFood(foodId, "Другое название", Nutrition.Zero)
        repo.deleteFood(foodId)
        assertEquals("Овсянка", repo.data.value.entriesOn(today).single().foodName)
        repo.updatePortion(entry.id, 75.0)
        assertEquals(150.0, repo.data.value.totalsOn(today).calories)
        assertEquals(200.0, repo.data.value.totalsOn(yesterday).calories)
        repo.deleteEntry(entry.id)
        assertEquals(Nutrition.Zero, repo.data.value.totalsOn(today))
        assertEquals(1, repo.data.value.entries.size)
    }

    @Test fun failedWriteDoesNotPublishOrLosePreviousData() = runTest {
        val storage = MemoryStorage()
        val repo = LocalDiaryRepository.open(storage)
        repo.saveFood(name = "First", nutrition = label)
        val before = repo.data.value
        val persisted = storage.content
        storage.failWrite = true
        assertFailsWith<DiaryRepositoryException.WriteFailure> { repo.saveFood(name = "Second", nutrition = label) }
        assertEquals(before, repo.data.value)
        assertEquals(persisted, storage.content)
    }

    @Test fun corruptOrFutureStorageIsNeverOverwritten() = runTest {
        for (text in listOf("broken json", "{\"schemaVersion\":2}",
            "{\"foods\":[{\"id\":\"a\",\"name\":\"\",\"per100g\":{\"calories\":0,\"protein\":0,\"fat\":0,\"carbs\":0}}]}")) {
            val storage = MemoryStorage(text)
            assertFails { LocalDiaryRepository.open(storage) }
            assertEquals(text, storage.content)
        }
    }

    @Test fun concurrentChangesAreSerializedWithoutLostWrites() = runTest {
        val storage = MemoryStorage()
        val repo = LocalDiaryRepository.open(storage)
        (1..25).map { async { repo.saveFood(name = "Food $it", nutrition = label) } }.awaitAll()
        assertEquals(25, repo.data.value.foods.size)
        assertEquals(25, repo.data.value.foods.map { it.id }.distinct().size)
        assertEquals(repo.data.value, LocalDiaryRepository.open(storage).data.value)
    }

    @Test fun invalidChangesLeaveStateUntouched() = runTest {
        val repo = LocalDiaryRepository.open(MemoryStorage())
        assertFailsWith<DiaryRepositoryException.InvalidInput> { repo.saveFood(name = " ", nutrition = label) }
        assertFailsWith<DiaryRepositoryException.InvalidInput> { repo.saveGoals(null, null) }
        repo.saveFood(name = "Valid", nutrition = label)
        val before = repo.data.value
        assertFailsWith<DiaryRepositoryException.InvalidInput> { repo.addEntry(before.foods.single().id, today, 0.0) }
        assertFailsWith<DiaryRepositoryException.NotFound> { repo.updatePortion("missing", 100.0) }
        assertEquals(before, repo.data.value)
    }
}
