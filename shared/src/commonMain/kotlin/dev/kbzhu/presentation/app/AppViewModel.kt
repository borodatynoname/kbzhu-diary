package dev.kbzhu.presentation.app

import androidx.lifecycle.SavedStateHandle
import dev.kbzhu.presentation.navigation.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.kbzhu.domain.repository.DiaryRepositoryException
import dev.kbzhu.domain.time.DateSource
import dev.kbzhu.domain.usecase.LoadDiaryUseCase
import dev.kbzhu.presentation.error.messageResource
import dev.kbzhu.resources.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

internal class AppViewModel(
    private val loadDiary: LoadDiaryUseCase,
    private val dates: DateSource,
    savedStateHandle: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {
    private val initialToday = dates.today()
    private val navigationState = NavigationSavedState(savedStateHandle)
    private val mutableState = MutableStateFlow(AppUiState(AppLoadState.Loading, initialToday, navigationState.restore(initialToday)))
    val state = mutableState.asStateFlow()
    private var loadJob: Job? = null
    private var dateJob: Job? = null

    init { navigationState.save(state.value.navigation); load() }

    fun retryLoad() {
        if (state.value.load !is AppLoadState.Ready) load()
    }

    private fun load() {
        if (loadJob?.isActive == true) return
        mutableState.update { it.copy(load = AppLoadState.Loading) }
        loadJob = viewModelScope.launch {
            try {
                val repository = loadDiary()
                mutableState.update { it.copy(load = AppLoadState.Ready(repository)) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: DiaryRepositoryException) {
                mutableState.update { it.copy(load = AppLoadState.Failed(e.messageResource())) }
            } catch (_: Exception) {
                mutableState.update { it.copy(load = AppLoadState.Failed(Res.string.load_error_hint)) }
            }
        }
    }

    fun selectDate(date: LocalDate) {
        navigate { it.copy(selectedDate = date.coerceAtMost(state.value.today)) }
    }

    fun selectToday() { selectDate(state.value.today) }

    fun selectTab(tab: AppTab) { navigate { it.copy(tab = tab, addFood = null) } }

    fun showDiaryToday() {
        navigate { it.copy(tab = AppTab.Diary, selectedDate = state.value.today, addFood = null) }
    }

    fun openAddFood() {
        navigate { old ->
            if (old.addFood != null) old else {
                val date = if (old.tab == AppTab.Diary) old.selectedDate else state.value.today
                val id = if (old.lastAddFoodId == Long.MAX_VALUE) 1 else old.lastAddFoodId + 1
                old.copy(selectedDate = date, addFood = AddFoodSession(id, date), lastAddFoodId = id)
            }
        }
    }

    fun closeAddFood() { navigate { it.copy(addFood = null) } }

    fun foodAdded() {
        navigate { it.copy(tab = AppTab.Diary, selectedDate = it.addFood?.date ?: it.selectedDate, addFood = null) }
    }

    fun back(): Boolean {
        val navigation = state.value.navigation
        return when {
            navigation.addFood != null -> { closeAddFood(); true }
            navigation.tab != AppTab.Home -> { selectTab(AppTab.Home); true }
            else -> false
        }
    }

    private fun navigate(transform: (AppNavigationState) -> AppNavigationState) {
        mutableState.update { it.copy(navigation = transform(it.navigation)) }
        navigationState.save(state.value.navigation)
    }

    fun onStart() {
        refreshDate()
        if (dateJob?.isActive == true) return
        dateJob = viewModelScope.launch {
            while (true) {
                delay(DateRefreshPolicy.CHECK_INTERVAL)
                refreshDate()
            }
        }
    }

    fun onStop() {
        dateJob?.cancel()
        dateJob = null
    }

    private fun refreshDate() {
        val today = dates.today()
        mutableState.update { old ->
            val navigation = old.navigation
            val selected = if (navigation.selectedDate == old.today || navigation.selectedDate > today) today else navigation.selectedDate
            val addFood = navigation.addFood?.let { if (it.date > today) it.copy(date = today) else it }
            old.copy(today = today, navigation = navigation.copy(selectedDate = selected, addFood = addFood))
        }
        navigationState.save(state.value.navigation)
    }
}
