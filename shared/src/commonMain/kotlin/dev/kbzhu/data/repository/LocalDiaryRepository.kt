package dev.kbzhu.data.repository

import dev.kbzhu.data.local.LocalStorage
import dev.kbzhu.domain.repository.DiaryRepository
import dev.kbzhu.domain.model.Nutrition
import dev.kbzhu.domain.model.UserProfile
import dev.kbzhu.domain.validation.validateFoodName
import dev.kbzhu.domain.model.Food
import dev.kbzhu.domain.model.DiaryEntry
import dev.kbzhu.domain.model.DiarySnapshot

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import dev.kbzhu.data.local.JsonDiaryCodec
import kotlin.random.Random

class LocalDiaryRepository private constructor(private val storage: LocalStorage, initial: DiarySnapshot) : DiaryRepository {
    private val mutableData = MutableStateFlow(initial)
    override val data: StateFlow<DiarySnapshot> = mutableData.asStateFlow()
    private val mutex = Mutex()

    override suspend fun saveGoals(profile: UserProfile?, manualTarget: Nutrition?) {
        change {
            require(profile != null || manualTarget != null)
            copy(profile = profile, manualTarget = manualTarget)
        }
    }

    override suspend fun saveFood(id: String?, name: String, nutrition: Nutrition): Food {
        val foodId = id ?: newId()
        val next = change {
            val cleanName = name.trim()
            validateFoodName(cleanName)
            nutrition.validateFood()
            if (id == null) copy(foods = foods + Food(foodId, cleanName, nutrition))
            else {
                require(foods.any { it.id == id })
                copy(foods = foods.map { if (it.id == id) it.copy(name = cleanName, per100g = nutrition) else it })
            }
        }
        return next.foods.first { it.id == foodId }
    }

    override suspend fun deleteFood(id: String) {
        change {
            require(foods.any { it.id == id })
            copy(foods = foods.filterNot { it.id == id })
        }
    }

    override suspend fun addEntry(foodId: String, date: LocalDate, grams: Double): DiaryEntry {
        val entryId = newId()
        val next = change {
            val food = foods.first { it.id == foodId }
            food.per100g.portion(grams)
            copy(entries = entries + DiaryEntry(entryId, date, food.name, food.per100g, grams))
        }
        return next.entries.first { it.id == entryId }
    }

    override suspend fun updatePortion(entryId: String, grams: Double): DiaryEntry {
        val next = change {
            require(entries.any { it.id == entryId })
            copy(entries = entries.map {
                if (it.id == entryId) {
                    it.per100g.portion(grams)
                    it.copy(grams = grams)
                } else it
            })
        }
        return next.entries.first { it.id == entryId }
    }

    override suspend fun deleteEntry(entryId: String) {
        change {
            require(entries.any { it.id == entryId })
            copy(entries = entries.filterNot { it.id == entryId })
        }
    }

    private suspend fun change(transform: DiarySnapshot.() -> DiarySnapshot) = mutex.withLock {
        withContext(Dispatchers.Default) {
            val next = mutableData.value.transform().validated()
            storage.write(JsonDiaryCodec.encode(next))
            mutableData.value = next
            next
        }
    }

    companion object {
        private fun newId() = Random.nextLong().toULong().toString(16) + Random.nextLong().toULong().toString(16)

        /** Failed reads/decoding propagate; never replace unreadable data with an empty diary. */
        suspend fun open(storage: LocalStorage): LocalDiaryRepository = withContext(Dispatchers.Default) {
            val initial = storage.read()?.let { JsonDiaryCodec.decode(it) } ?: DiarySnapshot()
            LocalDiaryRepository(storage, initial)
        }
    }
}
