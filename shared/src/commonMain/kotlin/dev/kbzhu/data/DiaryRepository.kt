package dev.kbzhu.data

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

interface LocalStorage {
    suspend fun read(): String?
    /** Must replace the previous value atomically, or throw without replacing it. */
    suspend fun write(value: String)
}

class DiaryRepository private constructor(private val storage: LocalStorage, initial: DiarySnapshot) {
    private val mutableData = MutableStateFlow(initial)
    val data: StateFlow<DiarySnapshot> = mutableData.asStateFlow()
    private val mutex = Mutex()

    suspend fun saveGoals(profile: UserProfile?, manualTarget: Nutrition?) = change {
        require(profile != null || manualTarget != null)
        copy(profile = profile, manualTarget = manualTarget)
    }

    suspend fun saveFood(id: String? = null, name: String, nutrition: Nutrition) = change {
        val cleanName = name.trim()
        validateFoodName(cleanName)
        nutrition.validateFood()
        if (id == null) copy(foods = foods + Food(newId(), cleanName, nutrition))
        else {
            require(foods.any { it.id == id })
            copy(foods = foods.map { if (it.id == id) it.copy(name = cleanName, per100g = nutrition) else it })
        }
    }

    suspend fun deleteFood(id: String) = change {
        require(foods.any { it.id == id })
        copy(foods = foods.filterNot { it.id == id })
    }

    suspend fun addEntry(foodId: String, date: LocalDate, grams: Double) = change {
        val food = foods.first { it.id == foodId }
        food.per100g.portion(grams)
        copy(entries = entries + DiaryEntry(newId(), date, food.name, food.per100g, grams))
    }

    suspend fun updatePortion(entryId: String, grams: Double) = change {
        require(entries.any { it.id == entryId })
        copy(entries = entries.map {
            if (it.id == entryId) {
                it.per100g.portion(grams)
                it.copy(grams = grams)
            } else it
        })
    }

    suspend fun deleteEntry(entryId: String) = change {
        require(entries.any { it.id == entryId })
        copy(entries = entries.filterNot { it.id == entryId })
    }

    private suspend fun change(transform: DiarySnapshot.() -> DiarySnapshot) = mutex.withLock {
        withContext(Dispatchers.Default) {
            val next = mutableData.value.transform().validated()
            storage.write(JsonDiaryCodec.encode(next))
            mutableData.value = next
        }
    }

    companion object {
        private fun newId() = Random.nextLong().toULong().toString(16) + Random.nextLong().toULong().toString(16)

        /** Failed reads/decoding propagate; never replace unreadable data with an empty diary. */
        suspend fun open(storage: LocalStorage): DiaryRepository = withContext(Dispatchers.Default) {
            val initial = storage.read()?.let { JsonDiaryCodec.decode(it) } ?: DiarySnapshot()
            DiaryRepository(storage, initial)
        }
    }
}
