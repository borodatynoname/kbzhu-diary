package dev.kbzhu.ui

import dev.kbzhu.ui.components.*

import dev.kbzhu.resources.*
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import dev.kbzhu.ui.theme.DiaryTheme
import dev.kbzhu.ui.theme.ScreenLayoutTokens
import androidx.compose.ui.unit.dp
import dev.kbzhu.di.ApplicationGraph
import org.koin.compose.KoinIsolatedContext
import org.koin.compose.koinInject
import org.koin.core.scope.Scope
import dev.kbzhu.presentation.operation.OperationStatus
import org.jetbrains.compose.resources.StringResource
import dev.kbzhu.presentation.navigation.AppTab
import dev.kbzhu.presentation.app.AppViewModel
import dev.kbzhu.presentation.app.AppUiState
import dev.kbzhu.presentation.app.AppLoadState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LifecycleStartEffect
import org.koin.compose.viewmodel.koinViewModel
import kotlinx.coroutines.launch

@Composable
fun App(graph: ApplicationGraph) {
    KoinIsolatedContext(graph.container) { AppRoute(graph) }
}

@Composable
private fun AppRoute(graph: ApplicationGraph) {
    val viewModel = koinViewModel<AppViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleStartEffect(viewModel) {
        viewModel.onStart()
        onStopOrDispose { viewModel.onStop() }
    }
    DiaryTheme {
        val load = state.load
        Surface(Modifier.fillMaxSize()) {
            when {
                load is AppLoadState.Ready -> DiaryApp(graph.diaryScope(load.repository), state, viewModel)
                load is AppLoadState.Failed -> Column(Modifier.safeDrawingPadding().padding(AppScaffoldTokens.LoadFailurePadding), verticalArrangement = Arrangement.spacedBy(ScreenLayoutTokens.SectionSpacing)) {
                    Text(stringResource(Res.string.load_error_title), style = MaterialTheme.typography.headlineSmall)
                    Text(stringResource(load.message))
                    Button(onClick = viewModel::retryLoad) { Text(stringResource(Res.string.retry)) }
                }
                else -> Box(Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        }
    }
}

@Composable
private fun DiaryApp(diaryScope: Scope, appState: AppUiState, appViewModel: AppViewModel) {
    val navigation = appState.navigation
    val addFood = navigation.addFood
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val operations = koinInject<OperationStatus>(scope = diaryScope)
    val busy by operations.busy.collectAsStateWithLifecycle()
    val canNavigate = { !operations.busy.value }
    val showMessage: (StringResource) -> Unit = { message -> scope.launch { snackbar.showSnackbar(getString(message)) } }
    val today = appState.today
    val selectedDate = navigation.selectedDate
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = addFood != null || navigation.tab != AppTab.Home,
    ) {
        if (canNavigate()) {
            focusManager.clearFocus()
            keyboard?.hide()
            appViewModel.back()
        }
    }
    Scaffold(
        modifier = Modifier.pointerInput(Unit) {
            detectTapGestures(onTap = { focusManager.clearFocus(); keyboard?.hide() })
        },
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            if (addFood == null && navigation.tab != AppTab.Profile) FloatingActionButton(
                onClick = { if (canNavigate()) appViewModel.openAddFood() },
                containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = MaterialTheme.shapes.large,
            ) { LineIcon(AppIcon.Plus, stringResource(Res.string.add_food), Modifier.size(AppScaffoldTokens.AddIconSize)) }
        },
        bottomBar = {
            if (addFood == null) NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = AppScaffoldTokens.NavigationElevation) {
                AppTab.entries.forEach { tab ->
                    val item = when (tab) {
                        AppTab.Home -> stringResource(Res.string.home) to AppIcon.Home
                        AppTab.Diary -> stringResource(Res.string.diary) to AppIcon.Diary
                        AppTab.Profile -> stringResource(Res.string.profile) to AppIcon.Profile
                    }
                    NavigationBarItem(selected = navigation.tab == tab, onClick = { if (canNavigate()) appViewModel.selectTab(tab) },
                        icon = { LineIcon(item.second) }, label = { Text(item.first) },
                        colors = NavigationBarItemDefaults.colors(indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedIconColor = MaterialTheme.colorScheme.primary, selectedTextColor = MaterialTheme.colorScheme.primary))
                }
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding).consumeWindowInsets(padding).fillMaxSize()) {
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (addFood != null) key(addFood.id) {
                FoodRoute(diaryScope, addFood, appViewModel,
                    { if (canNavigate()) appViewModel.closeAddFood() },
                    { if (appViewModel.state.value.navigation.addFood?.id == addFood.id) appViewModel.foodAdded() }, showMessage)
            } else when (navigation.tab) {
                AppTab.Home -> HomeRoute(diaryScope, today,
                    { if (canNavigate()) appViewModel.selectTab(AppTab.Profile) },
                    { if (canNavigate()) appViewModel.showDiaryToday() },
                    { if (canNavigate()) appViewModel.openAddFood() })
                AppTab.Diary -> DiaryRoute(diaryScope, selectedDate, today,
                    { if (canNavigate()) appViewModel.selectDate(it) },
                    { if (canNavigate()) appViewModel.openAddFood() }, showMessage)
                AppTab.Profile -> ProfileRoute(diaryScope, showMessage)
            }
        }
    }
}

private object AppScaffoldTokens {
    val LoadFailurePadding = 24.dp
    val AddIconSize = 28.dp
    val NavigationElevation = 0.dp
}
