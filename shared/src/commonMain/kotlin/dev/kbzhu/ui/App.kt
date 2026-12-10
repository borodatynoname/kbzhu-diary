package dev.kbzhu.ui

import dev.kbzhu.resources.*
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import dev.kbzhu.domain.repository.DiaryRepository
import dev.kbzhu.di.ApplicationGraph
import org.koin.compose.KoinIsolatedContext
import org.koin.compose.koinInject
import org.koin.core.scope.Scope
import dev.kbzhu.domain.usecase.LoadDiaryUseCase
import dev.kbzhu.domain.usecase.ObserveDiaryUseCase
import dev.kbzhu.domain.repository.DiaryRepositoryException
import dev.kbzhu.presentation.error.messageResource
import org.jetbrains.compose.resources.StringResource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

typealias SaveAction = (suspend () -> Unit, () -> Unit) -> Unit

@Composable
fun App(graph: ApplicationGraph) {
    KoinIsolatedContext(graph.container) { AppRoute(graph) }
}

@Composable
private fun AppRoute(graph: ApplicationGraph) {
    val loadDiary = koinInject<LoadDiaryUseCase>()
    DiaryTheme {
        var repository by remember(graph) { mutableStateOf<DiaryRepository?>(null) }
        var loadError by remember(graph) { mutableStateOf<StringResource?>(null) }
        var retry by remember { mutableIntStateOf(0) }
        LaunchedEffect(graph, retry) {
            loadError = null
            try { repository = loadDiary() }
            catch (e: CancellationException) { throw e }
            catch (e: DiaryRepositoryException) { loadError = e.messageResource() }
            catch (_: Exception) { loadError = Res.string.load_error_hint }
        }
        val repo = repository
        Surface(Modifier.fillMaxSize()) {
            when {
                repo != null -> DiaryApp(repo, graph.diaryScope(repo))
                loadError != null -> Column(Modifier.safeDrawingPadding().padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(stringResource(Res.string.load_error_title), style = MaterialTheme.typography.headlineSmall)
                    Text(stringResource(requireNotNull(loadError)))
                    Button(onClick = { retry++ }) { Text(stringResource(Res.string.retry)) }
                }
                else -> Box(Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        }
    }
}

@Composable
private fun DiaryApp(repo: DiaryRepository, diaryScope: Scope) {
    val observeDiary = koinInject<ObserveDiaryUseCase>(scope = diaryScope)
    val diary = observeDiary()
    val data by diary.collectAsState()
    var page by rememberSaveable { mutableIntStateOf(0) }
    var adding by rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    var busy by remember { mutableStateOf(false) }
    var today by remember { mutableStateOf(localToday()) }
    var selectedDate by remember { mutableStateOf(today) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            val next = localToday()
            if (selectedDate == today || selectedDate > next) selectedDate = next
            today = next
        }
    }
    val save: SaveAction = { operation, success ->
        if (!busy) {
            busy = true
            scope.launch {
                try {
                    operation()
                    focusManager.clearFocus()
                    keyboard?.hide()
                    success()
                }
                catch (e: CancellationException) { throw e }
                catch (e: DiaryRepositoryException) {
                    snackbar.showSnackbar(getString(e.messageResource()))
                }
                catch (_: Exception) {
                    snackbar.showSnackbar(getString(Res.string.save_error))
                } finally { busy = false }
            }
        }
    }
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = adding || page != 0,
    ) {
        if (!busy) {
            focusManager.clearFocus()
            keyboard?.hide()
            if (adding) adding = false else page = 0
        }
    }
    Scaffold(
        modifier = Modifier.pointerInput(Unit) {
            detectTapGestures(onTap = { focusManager.clearFocus(); keyboard?.hide() })
        },
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            if (!adding && page != 2) FloatingActionButton(
                onClick = { if (!busy) { if (page == 0) selectedDate = today; adding = true } },
                containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = MaterialTheme.shapes.large,
            ) { LineIcon(AppIcon.Plus, stringResource(Res.string.add_food), Modifier.size(28.dp)) }
        },
        bottomBar = {
            if (!adding) NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
                listOf(stringResource(Res.string.home) to AppIcon.Home, stringResource(Res.string.diary) to AppIcon.Journal, stringResource(Res.string.profile) to AppIcon.Profile).forEachIndexed { index, item ->
                    NavigationBarItem(selected = page == index, onClick = { if (!busy) page = index },
                        icon = { LineIcon(item.second) }, label = { Text(item.first) },
                        colors = NavigationBarItemDefaults.colors(indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedIconColor = MaterialTheme.colorScheme.primary, selectedTextColor = MaterialTheme.colorScheme.primary))
                }
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding).consumeWindowInsets(padding).fillMaxSize()) {
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (adding) AddFoodScreen(data, diaryScope, selectedDate, busy, save, { adding = false }, { page = 1; adding = false })
            else when (page) {
                0 -> DashboardScreen(data, today, { page = 2 }, { selectedDate = today; page = 1 }, { selectedDate = today; adding = true })
                1 -> DiaryScreen(data, diaryScope, selectedDate, today, { selectedDate = it }, { adding = true }, busy, save)
                else -> ProfileScreen(data, diaryScope, busy, save)
            }
        }
    }
}

private fun localToday() = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
