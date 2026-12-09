package dev.kbzhu.data

import dev.kbzhu.domain.calculation.estimateTarget
import dev.kbzhu.domain.model.Nutrition
import dev.kbzhu.domain.model.UserProfile
import dev.kbzhu.domain.validation.FoodLimits

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.random.Random

interface LocalStorage {
    suspend fun read(): String?
    /** Must replace the previous value atomically, or throw without replacing it. */
    suspend fun write(value: String)
}

@Serializable
data class Food(val id: String, val name: String, val per100g: Nutrition)

@Serializable
data class DiaryEntry(
    val id: String,
    val date: String,
    val foodName: String,
    val per100g: Nutrition,
    val grams: Double,
) {
    val nutrition: Nutrition get() = per100g.portion(grams)
}

@Serializable
data class DiaryData(
    val schemaVersion: Int = 1,
    val profile: UserProfile? = null,
    val manualTarget: Nutrition? = null,
    val foods: List<Food> = emptyList(),
    val entries: List<DiaryEntry> = emptyList(),
) {
    val target: Nutrition? get() = manualTarget ?: profile?.let(::estimateTarget)
    fun entriesOn(date: LocalDate): List<DiaryEntry> = entries.filter { it.date == date.toString() }
    fun totalsOn(date: LocalDate): Nutrition = entriesOn(date).fold(Nutrition.Zero) { sum, entry ->
        sum + entry.nutrition
    }

    fun validated(): DiaryData = apply {
        require(schemaVersion == 1) { "Unsupported storage version" }
        manualTarget?.validateTarget()
        if (manualTarget == null) profile?.let(::estimateTarget)
        require(foods.map { it.id }.distinct().size == foods.size)
        require(entries.map { it.id }.distinct().size == entries.size)
        foods.forEach { require(it.id.isNotBlank()); validateName(it.name); it.per100g.validateFood() }
        entries.forEach {
            require(it.id.isNotBlank())
            LocalDate.parse(it.date)
            validateName(it.foodName)
            it.per100g.validateFood().portion(it.grams)
        }
    }
}

private fun validateName(name: String) {
    require(name.isNotBlank() && name.length <= FoodLimits.MAX_NAME_LENGTH && name == name.trim())
}

class DiaryRepository private constructor(private val storage: LocalStorage, initial: DiaryData) {
    private val mutableData = MutableStateFlow(initial)
    val data: StateFlow<DiaryData> = mutableData.asStateFlow()
    private val mutex = Mutex()

    suspend fun saveGoals(profile: UserProfile?, manualTarget: Nutrition?) = change {
        require(profile != null || manualTarget != null)
        copy(profile = profile, manualTarget = manualTarget)
    }

    suspend fun saveFood(id: String? = null, name: String, nutrition: Nutrition) = change {
        val cleanName = name.trim()
        validateName(cleanName)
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
        copy(entries = entries + DiaryEntry(newId(), date.toString(), food.name, food.per100g, grams))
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

    private suspend fun change(transform: DiaryData.() -> DiaryData) = mutex.withLock {
        withContext(Dispatchers.Default) {
            val next = mutableData.value.transform().validated()
            storage.write(json.encodeToString(next))
            mutableData.value = next
        }
    }

    companion object {
        private val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }
        private fun newId() = Random.nextLong().toULong().toString(16) + Random.nextLong().toULong().toString(16)

        /** Failed reads/decoding propagate; never replace unreadable data with an empty diary. */
        suspend fun open(storage: LocalStorage): DiaryRepository = withContext(Dispatchers.Default) {
            val initial = storage.read()?.let { json.decodeFromString<DiaryData>(it).validated() } ?: DiaryData()
            DiaryRepository(storage, initial)
        }
    }
}
