package dev.kbzhu.domain.repository

import dev.kbzhu.domain.model.DiaryEntry
import dev.kbzhu.domain.model.DiarySnapshot
import dev.kbzhu.domain.model.Food
import dev.kbzhu.domain.model.Nutrition
import dev.kbzhu.domain.model.UserProfile
import kotlinx.coroutines.flow.StateFlow
import kotlinx.datetime.LocalDate

/**
 * An already loaded diary. Changes become observable only after persistence succeeds.
 * Mutations are serialized and throw [DiaryRepositoryException] on failure.
 * Cancellation before a commit prevents it. Once persistence starts, write and publication
 * finish together; a cancelled caller may therefore observe its committed change on reload.
 * CancellationException always propagates rather than becoming a repository failure.
 */
interface DiaryRepository {
    val data: StateFlow<DiarySnapshot>

    suspend fun saveGoals(profile: UserProfile?, manualTarget: Nutrition?)
    /** Returns the committed food, including its stable identity; null id creates a food. */
    suspend fun saveFood(id: String? = null, name: String, nutrition: Nutrition): Food
    suspend fun deleteFood(id: String)
    /** Snapshots the current food name/nutrition so subsequent food edits preserve history. */
    suspend fun addEntry(foodId: String, date: LocalDate, grams: Double): DiaryEntry
    suspend fun updatePortion(entryId: String, grams: Double): DiaryEntry
    suspend fun deleteEntry(entryId: String)
}
