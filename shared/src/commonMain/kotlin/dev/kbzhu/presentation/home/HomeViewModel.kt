package dev.kbzhu.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.kbzhu.domain.model.Nutrition
import dev.kbzhu.domain.time.DateSource
import dev.kbzhu.domain.usecase.ObserveDiaryDayUseCase
import kotlinx.coroutines.flow.*
import kotlinx.datetime.LocalDate
import kotlin.math.roundToInt

internal class HomeViewModel(observeDay: ObserveDiaryDayUseCase, dates: DateSource) : ViewModel() {
    private val today = MutableStateFlow(dates.today())
    val state = observeDay(today).map { day ->
        val target = day.target
        HomeUiState(day.date, day.total, target, day.entries, day.entries.takeLast(RECENT_ENTRY_COUNT).asReversed(),
            NutritionProgress(
                fraction(day.total.calories, target?.calories),
                target?.let { (day.total.calories / it.calories * PERCENTAGE_MULTIPLIER).roundToInt() },
                fraction(day.total.protein, target?.protein), fraction(day.total.fat, target?.fat), fraction(day.total.carbs, target?.carbs),
            ))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(), HomeUiState(today.value))

    fun setToday(date: LocalDate) { today.value = date }

    private fun fraction(value: Double, goal: Double?): Float =
        if (goal != null && goal > 0) (value / goal).toFloat().coerceIn(0f, 1f) else 0f

    private companion object {
        const val RECENT_ENTRY_COUNT = 3
        const val PERCENTAGE_MULTIPLIER = 100
    }
}
