package dev.kbzhu.ui

import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kbzhu.presentation.diary.DiaryEvent
import dev.kbzhu.presentation.diary.DiaryViewModel
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.scope.Scope

@Composable
internal fun DiaryRoute(scope: Scope, date: LocalDate, today: LocalDate, selectDate: (LocalDate) -> Unit, openAdd: () -> Unit, showMessage: (StringResource) -> Unit) {
    val vm = koinViewModel<DiaryViewModel>(scope = scope)
    LaunchedEffect(date, today) { vm.setSelection(date, today) }
    val state by vm.state.collectAsStateWithLifecycle()
    val effect by vm.effect.collectAsStateWithLifecycle()
    FeatureEffects(effect, vm::consumeEffect, showMessage)
    DiaryScreen(state, { event ->
        if (event is DiaryEvent.SelectDate) { if (vm.selectDate(event.date)) selectDate(event.date) }
        else vm.onEvent(event)
    }, openAdd)
}
