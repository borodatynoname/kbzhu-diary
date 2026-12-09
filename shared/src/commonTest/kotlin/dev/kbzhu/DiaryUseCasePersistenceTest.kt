package dev.kbzhu

import dev.kbzhu.data.local.LocalStorage
import dev.kbzhu.data.repository.LocalDiaryRepositoryLoader
import dev.kbzhu.domain.model.Nutrition
import dev.kbzhu.domain.usecase.*
import dev.kbzhu.fixtures.Version1DiaryFixtures
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.*

class DiaryUseCasePersistenceTest {
    @Test fun useCasesEditAndReopenAVersionOneDiaryWithoutLosingPrecisionOrHistory() = runTest {
        val storage = object : LocalStorage {
            var content = Version1DiaryFixtures.CompleteDiary
            override suspend fun read() = content
            override suspend fun write(value: String) { content = value }
        }
        val load = LoadDiaryUseCase(LocalDiaryRepositoryLoader(storage, StandardTestDispatcher(testScheduler)))
        val repo = load()
        val original = repo.data.value
        val food = SaveFoodUseCase(repo)(name = " New oats ", nutrition = Nutrition(200.0, 10.0, 5.0, 20.0))
        val date = LocalDate(2026, 12, 10)
        val entry = AddDiaryEntryUseCase(repo)(food.id, date, 37.54321)
        SaveFoodUseCase(repo)(food.id, "Edited oats", Nutrition.Zero)
        DeleteFoodUseCase(repo)(food.id)
        val updated = UpdateDiaryPortionUseCase(repo)(entry.id, 50.123456789)
        SaveNutritionGoalsUseCase(repo)(original.profile, null)
        SaveNutritionGoalsUseCase(repo)(repo.data.value.profile, original.manualTarget)
        val restored = load()
        assertEquals(repo.data.value, restored.data.value)
        assertEquals(original.profile, restored.data.value.profile)
        assertEquals(original.manualTarget, restored.data.value.target)
        assertEquals(original.foods, restored.data.value.foods)
        assertEquals(original.entries, restored.data.value.entries.filter { it.id != updated.id })
        val day = ObserveDiaryDayUseCase(restored)(flowOf(date)).first()
        assertEquals(listOf(updated), day.entries)
        assertEquals("New oats", updated.foodName)
        assertEquals(100.246913578, day.total.calories, 1e-12)
        DeleteDiaryEntryUseCase(restored)(updated.id)
        assertEquals(original, load().data.value)
    }
}
