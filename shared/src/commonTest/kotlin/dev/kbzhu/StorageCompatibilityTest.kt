package dev.kbzhu

import dev.kbzhu.domain.model.ActivityLevel
import dev.kbzhu.domain.model.Nutrition
import dev.kbzhu.domain.model.Sex
import dev.kbzhu.domain.model.UserProfile
import dev.kbzhu.domain.model.WeightGoal

import dev.kbzhu.domain.model.DiarySnapshot
import dev.kbzhu.data.repository.LocalDiaryRepository
import dev.kbzhu.data.local.LocalStorage
import dev.kbzhu.fixtures.Version1DiaryFixtures
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertNotNull

private class FixtureStorage(var document: String) : LocalStorage {
    override suspend fun read(): String = document
    override suspend fun write(value: String) { document = value }
}

class StorageCompatibilityTest {
    @Test fun omittedAndExplicitDefaultsLoadAsAnEmptyDiary() = runTest {
        for (document in listOf(Version1DiaryFixtures.OmittedDefaults, Version1DiaryFixtures.ExplicitDefaults)) {
            assertEquals(DiarySnapshot(), LocalDiaryRepository.open(FixtureStorage(document)).data.value)
        }
    }

    @Test fun profileOnlyDocumentUsesCalculatedTargetsAndDefaultCollections() = runTest {
        val diary = LocalDiaryRepository.open(FixtureStorage(Version1DiaryFixtures.CalculatedProfile)).data.value
        assertEquals(UserProfile(30, Sex.Male, 180.0, 80.0, ActivityLevel.Sedentary, WeightGoal.Maintain), diary.profile)
        assertNull(diary.manualTarget)
        val target = assertNotNull(diary.target)
        assertEquals(2136.0, target.calories, 1e-12)
        assertEquals(106.8, target.protein, 1e-12)
        assertEquals(71.2, target.fat, 1e-12)
        assertEquals(267.0, target.carbs, 1e-12)
        assertEquals(emptyList(), diary.foods)
        assertEquals(emptyList(), diary.entries)
    }

    @Test fun completeDocumentPreservesManualPrecisionAndHistoricalSnapshots() = runTest {
        val diary = LocalDiaryRepository.open(FixtureStorage(Version1DiaryFixtures.CompleteDiary)).data.value
        assertEquals(180.25, assertNotNull(diary.profile).heightCm)
        assertEquals(80.125, assertNotNull(diary.profile).weightKg)
        assertEquals(ActivityLevel.Light, assertNotNull(diary.profile).activity)
        assertEquals(WeightGoal.Gain, assertNotNull(diary.profile).goal)
        assertEquals(Nutrition(2200.125, 120.123456789, 60.007, 240.99999), diary.target)
        val entry = diary.entriesOn(LocalDate(2026, 12, 5)).single()
        assertEquals("fixture-entry", entry.id)
        assertEquals(LocalDate(2026, 12, 5), entry.date)
        assertEquals("Original oats", entry.foodName)
        assertEquals(37.54321, entry.grams)
        assertEquals(75.08642, entry.nutrition.calories, 1e-12)
        assertEquals("Stored oats", diary.foods.single().name)
        assertEquals(123.0, diary.foods.single().per100g.calories)
        assertEquals("Deleted sample food", diary.entriesOn(LocalDate(2026, 12, 4)).single().foodName)
    }

    @Test fun writingAnExistingDocumentPreservesItsStateAndVersionOneFieldNames() = runTest {
        val storage = FixtureStorage(Version1DiaryFixtures.CompleteDiary)
        val repository = LocalDiaryRepository.open(storage)
        val before = repository.data.value
        val food = before.foods.single()
        repository.saveFood(food.id, food.name, food.per100g)
        assertEquals(before, LocalDiaryRepository.open(storage).data.value)
        val json = Json.parseToJsonElement(storage.document).jsonObject
        assertEquals(setOf("schemaVersion", "profile", "manualTarget", "foods", "entries"), json.keys)
        assertEquals("1", json.getValue("schemaVersion").jsonPrimitive.content)
        val profile = json.getValue("profile").jsonObject
        assertEquals("Male", profile.getValue("sex").jsonPrimitive.content)
        assertEquals("Light", profile.getValue("activity").jsonPrimitive.content)
        assertEquals("Gain", profile.getValue("goal").jsonPrimitive.content)
    }
}
