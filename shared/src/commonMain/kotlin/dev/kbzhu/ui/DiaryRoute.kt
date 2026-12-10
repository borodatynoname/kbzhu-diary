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
internal fun DiaryRoute(diaryScope: Scope, date: LocalDate, today: LocalDate, selectDate: (LocalDate) -> Unit, openAdd: () -> Unit, showMessage: (StringResource) -> Unit) {
    val viewModel = koinViewModel<DiaryViewModel>(scope = diaryScope)
    LaunchedEffect(date, today) { viewModel.setSelection(date, today) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val effect by viewModel.effect.collectAsStateWithLifecycle()
    FeatureEffects(effect, viewModel::consumeEffect, showMessage)
    DiaryScreen(state, { event ->
        if (event is DiaryEvent.SelectDate) { if (viewModel.selectDate(event.date)) selectDate(event.date) }
        else viewModel.onEvent(event)
    }, openAdd)
}
