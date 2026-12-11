package dev.kbzhu.ui

import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kbzhu.presentation.home.HomeViewModel
import kotlinx.datetime.LocalDate
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.scope.Scope

@Composable
internal fun HomeRoute(diaryScope: Scope, today: LocalDate, openProfile: () -> Unit, openDiary: () -> Unit, openAdd: () -> Unit) {
    val viewModel = koinViewModel<HomeViewModel>(scope = diaryScope)
    LaunchedEffect(today) { viewModel.setToday(today) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    HomeScreen(state, openProfile, openDiary, openAdd)
}
