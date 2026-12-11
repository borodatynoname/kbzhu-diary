package dev.kbzhu

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelStore
import dev.kbzhu.domain.time.DateSource
import dev.kbzhu.domain.usecase.LoadDiaryUseCase
import dev.kbzhu.fakes.InMemoryDiaryRepository
import dev.kbzhu.presentation.app.AppViewModel
import dev.kbzhu.presentation.app.DateRefreshPolicy
import dev.kbzhu.presentation.navigation.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import kotlinx.datetime.LocalDate
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class AppNavigationTest {
    private val today = LocalDate(2026, 12, 10)
    private val past = LocalDate(2026, 12, 5)

    @Test fun tabsBackAndTodayActionsKeepDiarySelectionExplicit() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val vm = AppViewModel(LoadDiaryUseCase { InMemoryDiaryRepository() }, DateSource { today })
        val store = ViewModelStore().apply { put("app", vm) }
        try {
            assertFalse(vm.back())
            vm.selectTab(AppTab.Diary); vm.selectDate(past)
            vm.selectTab(AppTab.Profile); assertTrue(vm.back())
            assertEquals(AppTab.Home, vm.state.value.navigation.tab)
            vm.selectTab(AppTab.Diary)
            assertEquals(past, vm.state.value.navigation.selectedDate)
            vm.showDiaryToday()
            assertEquals(today, vm.state.value.navigation.selectedDate)
            assertEquals(AppTab.Diary, vm.state.value.navigation.tab)
        } finally { store.clear(); runCurrent(); Dispatchers.resetMain() }
    }

    @Test fun addUsesItsOriginDateAndEachNewVisitHasANewIdentity() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val vm = AppViewModel(LoadDiaryUseCase { InMemoryDiaryRepository() }, DateSource { today })
        val store = ViewModelStore().apply { put("app", vm) }
        try {
            vm.selectTab(AppTab.Diary); vm.selectDate(past); vm.openAddFood()
            val first = assertNotNull(vm.state.value.navigation.addFood)
            assertEquals(past, first.date)
            vm.openAddFood() // A duplicate event does not create another screen instance.
            assertEquals(first, vm.state.value.navigation.addFood)
            assertTrue(vm.back())
            assertNull(vm.state.value.navigation.addFood)
            assertEquals(AppTab.Diary, vm.state.value.navigation.tab)
            vm.openAddFood()
            val second = assertNotNull(vm.state.value.navigation.addFood)
            assertNotEquals(first.id, second.id)
            vm.closeAddFood(); vm.selectTab(AppTab.Home); vm.openAddFood()
            assertEquals(today, assertNotNull(vm.state.value.navigation.addFood).date)
            vm.foodAdded()
            assertNull(vm.state.value.navigation.addFood)
            assertEquals(AppTab.Diary, vm.state.value.navigation.tab)
            assertEquals(today, vm.state.value.navigation.selectedDate)
        } finally { store.clear(); runCurrent(); Dispatchers.resetMain() }
    }

    @Test fun midnightDoesNotRetargetAnAlreadyOpenAddScreen() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        var date = today
        val vm = AppViewModel(LoadDiaryUseCase { InMemoryDiaryRepository() }, DateSource { date })
        val store = ViewModelStore().apply { put("app", vm) }
        try {
            vm.onStart(); vm.openAddFood(); runCurrent()
            date = LocalDate(2026, 12, 11)
            advanceTimeBy(DateRefreshPolicy.CHECK_INTERVAL); runCurrent()
            assertEquals(date, vm.state.value.navigation.selectedDate)
            assertEquals(today, assertNotNull(vm.state.value.navigation.addFood).date)
            vm.foodAdded()
            assertEquals(today, vm.state.value.navigation.selectedDate)
        } finally { store.clear(); runCurrent(); Dispatchers.resetMain() }
    }

    @Test fun savedNavigationRestoresAnOpenVisitButClosedVisitsStayClosed() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val saved = SavedStateHandle()
        val load = LoadDiaryUseCase { InMemoryDiaryRepository() }
        val dates = DateSource { today }
        val first = AppViewModel(load, dates, saved)
        val firstStore = ViewModelStore().apply { put("app", first) }
        var nextStore: ViewModelStore? = null
        try {
            first.selectTab(AppTab.Diary); first.selectDate(past); first.openAddFood()
            val navigation = first.state.value.navigation
            val snapshot = saved.keys().associateWith { saved.get<Any?>(it) }
            firstStore.clear(); runCurrent()
            val restoredHandle = SavedStateHandle(snapshot)
            val restored = AppViewModel(load, dates, restoredHandle)
            nextStore = ViewModelStore().apply { put("app", restored) }
            assertEquals(navigation, restored.state.value.navigation)
            restored.closeAddFood()
            val afterClose = restoredHandle.keys().associateWith { restoredHandle.get<Any?>(it) }
            val restoredClosed = NavigationSavedState(SavedStateHandle(afterClose)).restore(today)
            assertNull(restoredClosed.addFood)
            assertEquals(past, restoredClosed.selectedDate)
            restored.openAddFood()
            assertNotEquals(navigation.addFood!!.id, restored.state.value.navigation.addFood!!.id)
        } finally { firstStore.clear(); nextStore?.clear(); runCurrent(); Dispatchers.resetMain() }
    }

    @Test fun invalidOrFutureSavedNavigationFallsBackSafely() {
        val saved = SavedStateHandle(mapOf(
            "navigation.tab" to "OldScreen",
            "navigation.selectedDate" to "2027-01-01",
            "navigation.addFood.id" to 4L,
            "navigation.addFood.date" to "broken date",
            "navigation.addFood.lastId" to -1L,
        ))
        val restored = NavigationSavedState(saved).restore(today)
        assertEquals(AppTab.Home, restored.tab)
        assertEquals(today, restored.selectedDate)
        assertEquals(AddFoodSession(4, today), restored.addFood)
        assertEquals(4L, restored.lastAddFoodId)
        val wrongTypes = SavedStateHandle(mapOf("navigation.tab" to 12, "navigation.selectedDate" to false, "navigation.addFood.id" to "bad"))
        assertEquals(AppNavigationState(selectedDate = today), NavigationSavedState(wrongTypes).restore(today))
    }
}
