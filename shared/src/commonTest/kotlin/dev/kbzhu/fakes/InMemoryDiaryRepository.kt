package dev.kbzhu.fakes

import dev.kbzhu.domain.model.DiaryEntry
import dev.kbzhu.domain.model.DiarySnapshot
import dev.kbzhu.domain.model.Food
import dev.kbzhu.domain.model.Nutrition
import dev.kbzhu.domain.model.UserProfile
import dev.kbzhu.domain.repository.DiaryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.datetime.LocalDate

/** Storage-free test double for consumers of the domain contract. */
internal class InMemoryDiaryRepository(initial: DiarySnapshot = DiarySnapshot()) : DiaryRepository {
    private val state = MutableStateFlow(initial.validated())
    override val data = state.asStateFlow()
    private var nextId = 0

    override suspend fun saveGoals(profile: UserProfile?, manualTarget: Nutrition?) {
        require(profile != null || manualTarget != null)
        state.value = state.value.copy(profile = profile, manualTarget = manualTarget).validated()
    }

    override suspend fun saveFood(id: String?, name: String, nutrition: Nutrition): Food {
        val food = Food(id ?: "food-${nextId++}", name.trim(), nutrition)
        val foods = state.value.foods
        require(id == null || foods.any { it.id == id })
        state.value = state.value.copy(foods = if (id == null) foods + food else foods.map {
            if (it.id == id) food else it
        }).validated()
        return food
    }

    override suspend fun deleteFood(id: String) {
        require(state.value.foods.any { it.id == id })
        state.value = state.value.copy(foods = state.value.foods.filterNot { it.id == id }).validated()
    }

    override suspend fun addEntry(foodId: String, date: LocalDate, grams: Double): DiaryEntry {
        val food = state.value.foods.first { it.id == foodId }
        val entry = DiaryEntry("entry-${nextId++}", date, food.name, food.per100g, grams)
        state.value = state.value.copy(entries = state.value.entries + entry).validated()
        return entry
    }

    override suspend fun updatePortion(entryId: String, grams: Double): DiaryEntry {
        val updated = state.value.entries.first { it.id == entryId }.copy(grams = grams)
        state.value = state.value.copy(entries = state.value.entries.map {
            if (it.id == entryId) updated else it
        }).validated()
        return updated
    }

    override suspend fun deleteEntry(entryId: String) {
        require(state.value.entries.any { it.id == entryId })
        state.value = state.value.copy(entries = state.value.entries.filterNot { it.id == entryId }).validated()
    }
}
