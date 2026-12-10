package dev.kbzhu

import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.SavedStateHandle
import org.koin.core.parameter.parametersOf
import dev.kbzhu.data.local.LocalStorage
import dev.kbzhu.data.time.SystemDateSource
import dev.kbzhu.di.ApplicationGraph
import dev.kbzhu.domain.repository.DiaryRepositoryException
import dev.kbzhu.domain.time.DateSource
import dev.kbzhu.domain.usecase.LoadDiaryUseCase
import dev.kbzhu.fakes.InMemoryDiaryRepository
import dev.kbzhu.presentation.app.*
import dev.kbzhu.resources.*
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModelTest {
    private val today = LocalDate(2026, 12, 10)
    private fun owner(vm: AppViewModel) = ViewModelStore().apply { put("app", vm) }

    @Test fun loadingFailureRetryAndDuplicateRequestsUseExplicitState() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val gate = CompletableDeferred<Unit>()
        val repository = InMemoryDiaryRepository()
        var attempts = 0
        val vm = AppViewModel(LoadDiaryUseCase {
            attempts++
            if (attempts == 1) { gate.await(); throw DiaryRepositoryException.CorruptStorage(IllegalArgumentException()) }
            repository
        }, DateSource { today })
        val store = owner(vm)
        try {
            assertEquals(AppLoadState.Loading, vm.state.value.load)
            runCurrent()
            vm.retryLoad(); runCurrent()
            assertEquals(1, attempts)
            gate.complete(Unit); runCurrent()
            assertEquals(AppLoadState.Failed(Res.string.storage_corrupt_error), vm.state.value.load)
            vm.retryLoad(); runCurrent()
            assertSame(repository, assertIs<AppLoadState.Ready>(vm.state.value.load).repository)
            vm.retryLoad(); runCurrent()
            assertEquals(2, attempts)
        } finally { store.clear(); runCurrent(); Dispatchers.resetMain() }
    }

    @Test fun clearingTheOwnerCancelsLoadWithoutPublishingAnError() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val gate = CompletableDeferred<Unit>()
        var cancelled = false
        val vm = AppViewModel(LoadDiaryUseCase {
            try { gate.await(); InMemoryDiaryRepository() } finally { cancelled = true }
        }, DateSource { today })
        val store = owner(vm)
        try {
            runCurrent()
            store.clear(); runCurrent()
            assertTrue(cancelled)
            assertEquals(AppLoadState.Loading, vm.state.value.load)
        } finally { store.clear(); runCurrent(); Dispatchers.resetMain() }
    }

    @Test fun midnightFollowsTodayButPreservesAnExplicitPastDay() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        var date = today
        val vm = AppViewModel(LoadDiaryUseCase { InMemoryDiaryRepository() }, DateSource { date })
        val store = owner(vm)
        try {
            vm.onStart(); runCurrent()
            date = LocalDate(2026, 12, 11)
            advanceTimeBy(DateRefreshPolicy.CHECK_INTERVAL); runCurrent()
            assertEquals(date, vm.state.value.today)
            assertEquals(date, vm.state.value.navigation.selectedDate)
            vm.selectDate(LocalDate(2026, 12, 5))
            date = LocalDate(2026, 12, 12)
            advanceTimeBy(DateRefreshPolicy.CHECK_INTERVAL); runCurrent()
            assertEquals(LocalDate(2026, 12, 5), vm.state.value.navigation.selectedDate)
            vm.selectToday()
            assertEquals(date, vm.state.value.navigation.selectedDate)
        } finally { store.clear(); runCurrent(); Dispatchers.resetMain() }
    }

    @Test fun foregroundRechecksTimeZoneAndClampsFutureSelection() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val clock = object : Clock { override fun now() = Instant.parse("2026-12-10T00:30:00Z") }
        var zone = TimeZone.of("UTC")
        val vm = AppViewModel(LoadDiaryUseCase { InMemoryDiaryRepository() }, SystemDateSource(clock) { zone })
        val store = owner(vm)
        try {
            vm.onStart(); runCurrent(); vm.onStop()
            zone = TimeZone.of("America/Los_Angeles")
            vm.onStart(); runCurrent()
            assertEquals(LocalDate(2026, 12, 9), vm.state.value.today)
            assertEquals(LocalDate(2026, 12, 9), vm.state.value.navigation.selectedDate)
            vm.selectDate(LocalDate(2027, 1, 1))
            assertEquals(LocalDate(2026, 12, 9), vm.state.value.navigation.selectedDate)
        } finally { store.clear(); runCurrent(); Dispatchers.resetMain() }
    }

    @Test fun dateMonitoringStopsInBackgroundAndDoesNotStartDuplicateTimers() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        var reads = 0
        val vm = AppViewModel(LoadDiaryUseCase { InMemoryDiaryRepository() }, DateSource { reads++; today })
        val store = owner(vm)
        try {
            vm.onStart(); vm.onStart(); runCurrent()
            val beforeTick = reads
            advanceTimeBy(DateRefreshPolicy.CHECK_INTERVAL); runCurrent()
            assertEquals(beforeTick + 1, reads)
            vm.onStop()
            val beforeStop = reads
            advanceTimeBy(DateRefreshPolicy.CHECK_INTERVAL * 3); runCurrent()
            assertEquals(beforeStop, reads)
            vm.onStart(); runCurrent()
            assertEquals(beforeStop + 1, reads)
            store.clear(); runCurrent()
            val beforeClear = reads
            advanceTimeBy(DateRefreshPolicy.CHECK_INTERVAL * 3); runCurrent()
            assertEquals(beforeClear, reads)
        } finally { store.clear(); runCurrent(); Dispatchers.resetMain() }
    }

    @Test fun aCancelledRootDoesNotPoisonTheApplicationSessionForANewOwner() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        val gate = CompletableDeferred<Unit>()
        var reads = 0
        val graph = ApplicationGraph(object : LocalStorage {
            override suspend fun read(): String {
                if (++reads == 1) gate.await()
                return "{}"
            }
            override suspend fun write(value: String) = error("No write expected")
        }, DateSource { today }, dispatcher)
        val first = graph.container.koin.get<AppViewModel> { parametersOf(SavedStateHandle()) }
        val firstStore = owner(first)
        var secondStore: ViewModelStore? = null
        try {
            runCurrent()
            firstStore.clear(); runCurrent()
            val second = graph.container.koin.get<AppViewModel> { parametersOf(SavedStateHandle()) }
            secondStore = owner(second)
            runCurrent()
            assertIs<AppLoadState.Ready>(second.state.value.load)
            assertEquals(AppLoadState.Loading, first.state.value.load)
            assertEquals(2, reads)
        } finally {
            firstStore.clear(); secondStore?.clear(); runCurrent()
            graph.close(); Dispatchers.resetMain()
        }
    }
}
