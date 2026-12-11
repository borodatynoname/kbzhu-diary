package dev.kbzhu.presentation.food

import androidx.lifecycle.SavedStateHandle
import dev.kbzhu.presentation.input.NutritionInputValues

internal data class StoredFoodDraft(
    val mode: FoodInputMode, val form: FoodFormState, val selectedId: String?, val grams: String, val search: String,
    val pendingCreate: Boolean = false, val pendingEntry: Boolean = false,
)

/** Primitive UI checkpoint in the root SavedStateHandle, never the persistent diary file. */
internal class FoodDraftPersistence(private val root: SavedStateHandle, private val visitId: Long) {
    fun read(): StoredFoodDraft? {
        val raw = root.get<Any?>(key(visitId)) as? List<*> ?: return null
        if (raw.size != CHECKPOINT_FIELD_COUNT || raw.any { it !is String } || raw[0] != CHECKPOINT_VERSION) return null
        val v = raw.map { it as String }
        return StoredFoodDraft(FoodInputMode.entries.firstOrNull { it.name == v[1] } ?: FoodInputMode.Library,
            FoodFormState(v[2], NutritionInputValues(v[3], v[4], v[5], v[6])), v[7].ifEmpty { null }, v[8], v[9], v[10] == "true", v[11] == "true")
    }
    fun write(value: StoredFoodDraft) {
        val n = value.form.nutrition
        root[key(visitId)] = arrayListOf(CHECKPOINT_VERSION, value.mode.name, value.form.name, n.calories, n.protein, n.fat, n.carbs,
            value.selectedId.orEmpty(), value.grams, value.search, value.pendingCreate.toString(), value.pendingEntry.toString())
    }
    companion object {
        private const val CHECKPOINT_VERSION = "1"
        // Version, mode, name, four nutrient strings, selected ID, grams, search and two pending flags.
        private const val CHECKPOINT_FIELD_COUNT = 12
        private fun key(id: Long) = "food.visit.$id"
        fun clear(root: SavedStateHandle, id: Long) { root.remove<List<String>>(key(id)) }
    }
}
