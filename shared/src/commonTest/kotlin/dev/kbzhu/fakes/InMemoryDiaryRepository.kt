package dev.kbzhu.fakes

import dev.kbzhu.domain.model.DiaryEntry
import dev.kbzhu.domain.model.DiarySnapshot
import dev.kbzhu.domain.model.Food
import dev.kbzhu.domain.model.Nutrition
import dev.kbzhu.domain.model.UserProfile
import dev.kbzhu.domain.repository.DiaryRepositoryException
import dev.kbzhu.domain.repository.DiaryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.datetime.LocalDate

/** Storage-free test double for consumers of the domain contract. */
internal class InMemoryDiaryRepository(initial: DiarySnapshot = DiarySnapshot()) : DiaryRepository {
    private val state = MutableStateFlow(initial.checked())
    override val data = state.asStateFlow()
    private var nextId = 0

    private fun DiarySnapshot.checked() = validate { validated() }
    private inline fun <T> validate(block: () -> T): T = try { block() } catch (e: IllegalArgumentException) {
        throw DiaryRepositoryException.InvalidInput(e)
    }

    override suspend fun saveGoals(profile: UserProfile?, manualTarget: Nutrition?) {
        validate { require(profile != null || manualTarget != null) }
        state.value = state.value.copy(profile = profile, manualTarget = manualTarget).checked()
    }

    override suspend fun saveFood(id: String?, name: String, nutrition: Nutrition): Food {
        val food = Food(id ?: "food-${nextId++}", name.trim(), nutrition)
        val foods = state.value.foods
        if (id != null && foods.none { it.id == id }) throw DiaryRepositoryException.NotFound()
        state.value = state.value.copy(foods = if (id == null) foods + food else foods.map {
            if (it.id == id) food else it
        }).checked()
        return food
    }

    override suspend fun deleteFood(id: String) {
        if (state.value.foods.none { it.id == id }) throw DiaryRepositoryException.NotFound()
        state.value = state.value.copy(foods = state.value.foods.filterNot { it.id == id }).checked()
    }

    override suspend fun addEntry(foodId: String, date: LocalDate, grams: Double): DiaryEntry {
        val food = state.value.foods.firstOrNull { it.id == foodId } ?: throw DiaryRepositoryException.NotFound()
        val entry = DiaryEntry("entry-${nextId++}", date, food.name, food.per100g, grams)
        state.value = state.value.copy(entries = state.value.entries + entry).checked()
        return entry
    }

    override suspend fun updatePortion(entryId: String, grams: Double): DiaryEntry {
        val entry = state.value.entries.firstOrNull { it.id == entryId } ?: throw DiaryRepositoryException.NotFound()
        val updated = entry.copy(grams = grams)
        state.value = state.value.copy(entries = state.value.entries.map {
            if (it.id == entryId) updated else it
        }).checked()
        return updated
    }

    override suspend fun deleteEntry(entryId: String) {
        if (state.value.entries.none { it.id == entryId }) throw DiaryRepositoryException.NotFound()
        state.value = state.value.copy(entries = state.value.entries.filterNot { it.id == entryId }).checked()
    }
}
