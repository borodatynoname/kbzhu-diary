package dev.kbzhu

import androidx.lifecycle.ViewModelStore
import dev.kbzhu.domain.model.*
import dev.kbzhu.domain.time.DateSource
import dev.kbzhu.domain.usecase.ObserveDiaryDayUseCase
import dev.kbzhu.fakes.InMemoryDiaryRepository
import dev.kbzhu.presentation.home.HomeViewModel
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.test.*
import kotlinx.datetime.LocalDate
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {
    @Test fun emptyProgressExcessRecentEntriesAndDayChangesFollowObservedData() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val today = LocalDate(2026, 12, 10)
        val tomorrow = LocalDate(2026, 12, 11)
        val repo = InMemoryDiaryRepository()
        val vm = HomeViewModel(ObserveDiaryDayUseCase(repo), DateSource { today })
        val store = ViewModelStore().apply { put("home", vm) }
        val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.state.collect {} }
        try {
            runCurrent()
            assertEquals(Nutrition.Zero, vm.state.value.total)
            assertNull(vm.state.value.target)
            assertNull(vm.state.value.progress.caloriesPercent)
            repo.saveGoals(null, Nutrition(1000.0, 100.0, 0.0, 100.0))
            val food = repo.saveFood(name = "Oats", nutrition = Nutrition(200.0, 10.0, 5.0, 20.0))
            val first = repo.addEntry(food.id, today, 375.0)
            runCurrent()
            assertEquals(75, vm.state.value.progress.caloriesPercent)
            assertEquals(0.75f, vm.state.value.progress.caloriesFraction)
            assertEquals(0f, vm.state.value.progress.fatFraction)
            val entries = (1..3).map { repo.addEntry(food.id, today, 100.0) }
            runCurrent()
            assertEquals(135, vm.state.value.progress.caloriesPercent)
            assertEquals(1f, vm.state.value.progress.caloriesFraction)
            assertEquals(entries.asReversed(), vm.state.value.recentEntries)
            assertEquals(listOf(first) + entries, vm.state.value.entries)
            vm.setToday(tomorrow); runCurrent()
            assertEquals(tomorrow, vm.state.value.today)
            assertEquals(Nutrition.Zero, vm.state.value.total)
            assertTrue(vm.state.value.recentEntries.isEmpty())
            repo.addEntry(food.id, tomorrow, 50.0); runCurrent()
            assertEquals(100.0, vm.state.value.total.calories)
        } finally { collector.cancel(); store.clear(); runCurrent(); Dispatchers.resetMain() }
    }
}
