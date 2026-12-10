package dev.kbzhu.presentation.navigation

import androidx.lifecycle.SavedStateHandle
import kotlinx.datetime.LocalDate

internal class NavigationSavedState(private val handle: SavedStateHandle) {
    fun restore(today: LocalDate): AppNavigationState {
        val tab = AppTab.entries.firstOrNull { it.name == string(TAB) } ?: AppTab.Home
        val date = parseDate(string(DATE), today).coerceAtMost(today)
        val addId = long(ADD_ID)?.takeIf { it > 0 }
        val add = addId?.let { AddFoodSession(it, parseDate(string(ADD_DATE), date).coerceAtMost(today)) }
        val lastId = maxOf(long(LAST_ADD_ID)?.coerceAtLeast(0) ?: 0, addId ?: 0)
        return AppNavigationState(tab, date, add, lastId)
    }

    fun save(state: AppNavigationState) {
        handle[TAB] = state.tab.name
        handle[DATE] = state.selectedDate.toString()
        handle[ADD_ID] = state.addFood?.id
        handle[ADD_DATE] = state.addFood?.date?.toString()
        handle[LAST_ADD_ID] = state.lastAddFoodId
    }

    private fun string(key: String) = handle.get<Any?>(key) as? String
    private fun long(key: String) = handle.get<Any?>(key) as? Long

    private fun parseDate(value: String?, fallback: LocalDate): LocalDate =
        value?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: fallback

    private companion object {
        const val TAB = "navigation.tab"
        const val DATE = "navigation.selectedDate"
        const val ADD_ID = "navigation.addFood.id"
        const val ADD_DATE = "navigation.addFood.date"
        const val LAST_ADD_ID = "navigation.addFood.lastId"
    }
}
