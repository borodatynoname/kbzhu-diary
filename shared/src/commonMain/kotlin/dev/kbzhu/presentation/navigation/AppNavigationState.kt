package dev.kbzhu.presentation.navigation

import kotlinx.datetime.LocalDate

internal enum class AppTab { Home, Diary, Profile }
internal data class AddFoodSession(val id: Long, val date: LocalDate)

internal data class AppNavigationState(
    val tab: AppTab = AppTab.Home,
    val selectedDate: LocalDate,
    val addFood: AddFoodSession? = null,
    val lastAddFoodId: Long = 0,
)
