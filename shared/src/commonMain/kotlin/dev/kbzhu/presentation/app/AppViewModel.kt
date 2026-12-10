package dev.kbzhu.presentation.app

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

internal class AppViewModel(private val loadDiary: LoadDiaryUseCase, private val dates: DateSource) : ViewModel() {
    private val initialToday = dates.today()
    private val mutableState = MutableStateFlow(AppUiState(AppLoadState.Loading, initialToday, initialToday))
    val state = mutableState.asStateFlow()
    private var loadJob: Job? = null
    private var dateJob: Job? = null

    init { load() }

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
        mutableState.update { it.copy(selectedDate = date.coerceAtMost(it.today)) }
    }

    fun selectToday() { selectDate(state.value.today) }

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
            val selected = if (old.selectedDate == old.today || old.selectedDate > today) today else old.selectedDate
            old.copy(today = today, selectedDate = selected)
        }
    }
}
