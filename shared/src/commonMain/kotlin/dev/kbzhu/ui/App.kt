package dev.kbzhu.ui

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.kbzhu.data.DiaryRepository
import dev.kbzhu.data.LocalStorage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

typealias SaveAction = (suspend () -> Unit, () -> Unit) -> Unit

@Composable
fun App(storage: LocalStorage) {
    val colors = if (isSystemInDarkTheme()) darkColorScheme(primary = Color(0xFFA8D5BA), onPrimary = Color(0xFF103823),
            primaryContainer = Color(0xFF284E37), onPrimaryContainer = Color(0xFFD8EBDC),
            secondaryContainer = Color(0xFF344A3B), onSecondaryContainer = Color(0xFFD8EBDC))
        else lightColorScheme(primary = Color(0xFF35674A), primaryContainer = Color(0xFFD8EBDC),
            onPrimaryContainer = Color(0xFF173B27), secondary = Color(0xFF47634E),
            secondaryContainer = Color(0xFFDCE9DC), onSecondaryContainer = Color(0xFF173B27),
            surface = Color(0xFFF9FAF6), surfaceContainer = Color(0xFFF0F4ED), background = Color(0xFFF9FAF6))
    MaterialTheme(colorScheme = colors) {
        var repository by remember(storage) { mutableStateOf<DiaryRepository?>(null) }
        var loadFailed by remember { mutableStateOf(false) }
        var retry by remember { mutableIntStateOf(0) }
        LaunchedEffect(storage, retry) {
            loadFailed = false
            try { repository = DiaryRepository.open(storage) }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { loadFailed = true }
        }
        val repo = repository
        Surface(Modifier.fillMaxSize()) {
            when {
                repo != null -> DiaryApp(repo)
                loadFailed -> Column(Modifier.safeDrawingPadding().padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text("Не удалось открыть дневник", style = MaterialTheme.typography.headlineSmall)
                    Text("Данные сохранены без изменений. Проверьте свободное место и повторите попытку. Если ошибка сохраняется, не удаляйте приложение: это может удалить данные.")
                    Button(onClick = { retry++ }) { Text("Повторить") }
                }
                else -> Box(Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        }
    }
}

@Composable
private fun DiaryApp(repo: DiaryRepository) {
    val data by repo.data.collectAsState()
    var page by rememberSaveable { mutableIntStateOf(0) }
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
                catch (_: Exception) {
                    snackbar.showSnackbar("Не удалось сохранить. Проверьте свободное место и повторите попытку.")
                } finally { busy = false }
            }
        }
    }
    Scaffold(
        modifier = Modifier.pointerInput(Unit) {
            detectTapGestures(onTap = { focusManager.clearFocus(); keyboard?.hide() })
        },
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            NavigationBar {
                listOf("Дневник" to "◷", "Продукты" to "☷", "Профиль" to "○").forEachIndexed { index, item ->
                    NavigationBarItem(selected = page == index, onClick = { if (!busy) page = index },
                        icon = { Text(item.second) }, label = { Text(item.first) })
                }
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding).consumeWindowInsets(padding).fillMaxSize()) {
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            when (page) {
                0 -> DiaryScreen(data, repo, selectedDate, today, { selectedDate = it }, { page = 1 }, { page = 2 }, busy, save)
                1 -> FoodsScreen(data, repo, busy, save)
                else -> ProfileScreen(data, repo, busy, save)
            }
        }
    }
}

private fun localToday() = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
