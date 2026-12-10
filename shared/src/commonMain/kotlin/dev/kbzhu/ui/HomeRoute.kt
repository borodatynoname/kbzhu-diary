package dev.kbzhu.ui

import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kbzhu.presentation.home.HomeViewModel
import kotlinx.datetime.LocalDate
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.scope.Scope

@Composable
internal fun HomeRoute(scope: Scope, today: LocalDate, openProfile: () -> Unit, openDiary: () -> Unit, openAdd: () -> Unit) {
    val vm = koinViewModel<HomeViewModel>(scope = scope)
    LaunchedEffect(today) { vm.setToday(today) }
    val state by vm.state.collectAsStateWithLifecycle()
    HomeScreen(state, openProfile, openDiary, openAdd)
}
