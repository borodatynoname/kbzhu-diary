package dev.kbzhu.data.repository

import dev.kbzhu.data.local.LocalStorage
import dev.kbzhu.domain.repository.DiaryRepositoryException
import dev.kbzhu.domain.repository.DiaryRepository
import dev.kbzhu.domain.model.Nutrition
import dev.kbzhu.domain.model.UserProfile
import dev.kbzhu.domain.validation.validateFoodName
import dev.kbzhu.domain.model.Food
import dev.kbzhu.domain.model.DiaryEntry
import dev.kbzhu.domain.model.DiarySnapshot

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import dev.kbzhu.data.local.JsonDiaryCodec
import kotlin.random.Random

class LocalDiaryRepository private constructor(
    private val storage: LocalStorage,
    initial: DiarySnapshot,
    private val workerDispatcher: CoroutineDispatcher,
) : DiaryRepository {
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
                if (foods.none { it.id == id }) throw DiaryRepositoryException.NotFound()
                copy(foods = foods.map { if (it.id == id) it.copy(name = cleanName, per100g = nutrition) else it })
            }
        }
        return next.foods.first { it.id == foodId }
    }

    override suspend fun deleteFood(id: String) {
        change {
            if (foods.none { it.id == id }) throw DiaryRepositoryException.NotFound()
            copy(foods = foods.filterNot { it.id == id })
        }
    }

    override suspend fun addEntry(foodId: String, date: LocalDate, grams: Double): DiaryEntry {
        val entryId = newId()
        val next = change {
            val food = foods.firstOrNull { it.id == foodId } ?: throw DiaryRepositoryException.NotFound()
            food.per100g.portion(grams)
            copy(entries = entries + DiaryEntry(entryId, date, food.name, food.per100g, grams))
        }
        return next.entries.first { it.id == entryId }
    }

    override suspend fun updatePortion(entryId: String, grams: Double): DiaryEntry {
        val next = change {
            if (entries.none { it.id == entryId }) throw DiaryRepositoryException.NotFound()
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
            if (entries.none { it.id == entryId }) throw DiaryRepositoryException.NotFound()
            copy(entries = entries.filterNot { it.id == entryId })
        }
    }

    private suspend fun change(transform: DiarySnapshot.() -> DiarySnapshot): DiarySnapshot =
        withContext(workerDispatcher) {
            mutex.withLock {
                currentCoroutineContext().ensureActive()
                val next = try {
                    mutableData.value.transform().validated()
                } catch (e: IllegalArgumentException) {
                    throw DiaryRepositoryException.InvalidInput(e)
                }
                val encoded = JsonDiaryCodec.encode(next)
                currentCoroutineContext().ensureActive()
                // Once atomic replacement starts, complete publication even if the caller is cancelled.
                // Otherwise disk could contain a newer snapshot than observers see.
                withContext(NonCancellable) {
                    try {
                        storage.write(encoded)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        throw DiaryRepositoryException.WriteFailure(e)
                    }
                    mutableData.value = next
                }
                currentCoroutineContext().ensureActive()
                next
            }
        }

    companion object {
        private fun newId() = Random.nextLong().toULong().toString(16) + Random.nextLong().toULong().toString(16)

        /** Failed reads/decoding propagate; never replace unreadable data with an empty diary. */
        suspend fun open(
            storage: LocalStorage,
            workerDispatcher: CoroutineDispatcher = Dispatchers.Default,
        ): LocalDiaryRepository = withContext(workerDispatcher) {
            val document = try {
                storage.read()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                throw DiaryRepositoryException.ReadFailure(e)
            }
            currentCoroutineContext().ensureActive()
            val initial = document?.let(JsonDiaryCodec::decode) ?: DiarySnapshot()
            LocalDiaryRepository(storage, initial, workerDispatcher)
        }
    }
}
