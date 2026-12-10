package dev.kbzhu.ui

import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kbzhu.domain.model.DiarySnapshot
import dev.kbzhu.presentation.diary.DiaryViewModel
import kotlinx.datetime.LocalDate
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.scope.Scope

@Composable
internal fun DiaryRoute(scope: Scope, date: LocalDate, today: LocalDate, selectDate: (LocalDate) -> Unit, openAdd: () -> Unit, busy: Boolean, save: SaveAction) {
    val vm = koinViewModel<DiaryViewModel>(scope = scope)
    LaunchedEffect(date, today) { vm.setSelection(date, today) }
    val state by vm.state.collectAsStateWithLifecycle()
    // Temporary R19 screen adapter; R20 wires the ViewModel's editors and mutations.
    DiaryScreen(DiarySnapshot(manualTarget = state.target, entries = state.allEntries), scope, state.date, state.today,
        { if (vm.selectDate(it)) selectDate(it) }, openAdd, busy, save)
}
