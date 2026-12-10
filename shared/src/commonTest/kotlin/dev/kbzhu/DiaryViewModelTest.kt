package dev.kbzhu

import androidx.lifecycle.ViewModelStore
import dev.kbzhu.domain.model.*
import dev.kbzhu.domain.repository.*
import dev.kbzhu.domain.time.DateSource
import dev.kbzhu.domain.usecase.*
import dev.kbzhu.fakes.InMemoryDiaryRepository
import dev.kbzhu.presentation.diary.DiaryViewModel
import dev.kbzhu.presentation.operation.OperationStatus
import dev.kbzhu.resources.*
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import kotlinx.datetime.LocalDate
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class DiaryViewModelTest {
    private val today = LocalDate(2026, 12, 10)
    private val past = LocalDate(2026, 12, 5)
    private fun vm(repo: DiaryRepository, operations: OperationStatus = OperationStatus()) = DiaryViewModel(
        ObserveDiaryUseCase(repo), UpdateDiaryPortionUseCase(repo), DeleteDiaryEntryUseCase(repo),
        CalculatePortionNutritionUseCase(), DateSource { today }, operations)

    @Test fun daysFutureValidationExactPortionsAndDeletionRemainIndependent() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val repo = InMemoryDiaryRepository()
        val food = repo.saveFood(name = "Oats", nutrition = Nutrition(200.0, 10.0, 5.0, 20.0))
        val current = repo.addEntry(food.id, today, 37.54321)
        val historical = repo.addEntry(food.id, past, 100.0)
        val vm = vm(repo); val store = ViewModelStore().apply { put("diary", vm) }
        try {
            runCurrent()
            assertEquals(setOf(today, past), vm.state.value.markedDates)
            assertFalse(vm.selectDate(LocalDate(2027, 1, 1)))
            assertEquals(today, vm.state.value.date)
            vm.edit(current.id)
            assertEquals("37,54321", vm.state.value.editing!!.grams)
            vm.changeGrams("0"); vm.savePortion()
            assertEquals(Res.string.error_portion, vm.state.value.editing!!.error)
            assertEquals(37.54321, repo.data.value.entriesOn(today).single().grams)
            vm.changeGrams("50,123456789"); vm.savePortion(); runCurrent()
            assertNull(vm.state.value.editing)
            assertEquals(50.123456789, repo.data.value.entriesOn(today).single().grams)
            assertEquals(listOf(historical), repo.data.value.entriesOn(past))
            vm.requestDelete(current.id); vm.confirmDelete(); vm.confirmDelete(); runCurrent()
            assertEquals(listOf(historical), repo.data.value.entries)
            vm.selectDate(past)
            assertEquals(listOf(historical), vm.state.value.entries)
        } finally { store.clear(); runCurrent(); Dispatchers.resetMain() }
    }

    @Test fun pendingSaveBlocksDuplicatesAndFailureKeepsTheDraftForExplicitRetry() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val backing = InMemoryDiaryRepository()
        val food = backing.saveFood(name = "Oats", nutrition = Nutrition(200.0, 10.0, 5.0, 20.0))
        val entry = backing.addEntry(food.id, today, 100.0)
        val gate = CompletableDeferred<Unit>(); var calls = 0; var fail = true
        val repo = object : DiaryRepository by backing {
            override suspend fun updatePortion(entryId: String, grams: Double): DiaryEntry {
                calls++; gate.await()
                if (fail) throw DiaryRepositoryException.WriteFailure(IllegalStateException("Full"))
                return backing.updatePortion(entryId, grams)
            }
        }
        val vm = vm(repo); val store = ViewModelStore().apply { put("diary", vm) }
        try {
            vm.edit(entry.id); vm.changeGrams("37,5"); vm.savePortion(); vm.savePortion()
            assertTrue(vm.state.value.busy); assertEquals(1, calls)
            assertFalse(vm.selectDate(past))
            gate.complete(Unit); runCurrent()
            assertFalse(vm.state.value.busy)
            assertEquals("37,5", vm.state.value.editing!!.grams)
            assertEquals(Res.string.save_error, vm.effect.value!!.message)
            val effect = vm.effect.value!!; vm.consumeEffect(effect.id); assertNull(vm.effect.value)
            fail = false; vm.savePortion(); runCurrent()
            assertEquals(2, calls)
            assertEquals(37.5, backing.data.value.entries.single().grams)
            assertNull(vm.state.value.editing)
        } finally { store.clear(); runCurrent(); Dispatchers.resetMain() }
    }

    @Test fun pendingDeletionIsNotDuplicatedAndCanRetryAfterFailure() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val backing = InMemoryDiaryRepository()
        val food = backing.saveFood(name = "Oats", nutrition = Nutrition.Zero)
        val entry = backing.addEntry(food.id, today, 100.0)
        val gate = CompletableDeferred<Unit>(); var calls = 0; var fail = true
        val repo = object : DiaryRepository by backing {
            override suspend fun deleteEntry(entryId: String) {
                calls++; gate.await()
                if (fail) throw DiaryRepositoryException.WriteFailure(IllegalStateException())
                backing.deleteEntry(entryId)
            }
        }
        val vm = vm(repo); val store = ViewModelStore().apply { put("diary", vm) }
        try {
            vm.requestDelete(entry.id); vm.confirmDelete(); vm.confirmDelete()
            assertEquals(1, calls)
            gate.complete(Unit); runCurrent(); assertNotNull(vm.state.value.deleting)
            fail = false; vm.confirmDelete(); runCurrent(); vm.confirmDelete()
            assertEquals(2, calls); assertTrue(backing.data.value.entries.isEmpty())
        } finally { store.clear(); runCurrent(); Dispatchers.resetMain() }
    }

    @Test fun anotherOwnersPendingCommandBlocksDateChangesAndWrites() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val backing = InMemoryDiaryRepository()
        val food = backing.saveFood(name = "Oats", nutrition = Nutrition.Zero)
        val entry = backing.addEntry(food.id, today, 100.0)
        val operations = OperationStatus(); val vm = vm(backing, operations)
        val store = ViewModelStore().apply { put("diary", vm) }
        try {
            runCurrent()
            assertTrue(operations.tryStart())
            assertFalse(vm.selectDate(past))
            assertEquals(today, vm.state.value.date)
            vm.edit(entry.id); vm.changeGrams("37,5"); vm.savePortion(); runCurrent()
            assertEquals(100.0, backing.data.value.entries.single().grams)
            assertNotNull(vm.state.value.editing)
            assertNull(vm.effect.value)
            operations.finish()
            vm.savePortion(); runCurrent()
            assertEquals(37.5, backing.data.value.entries.single().grams)
            assertTrue(vm.selectDate(past))
        } finally { store.clear(); runCurrent(); Dispatchers.resetMain() }
    }

    @Test fun ownerCancellationReleasesTheNavigationGuardWithoutAnErrorEffect() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val backing = InMemoryDiaryRepository()
        val food = backing.saveFood(name = "Oats", nutrition = Nutrition.Zero)
        val entry = backing.addEntry(food.id, today, 100.0)
        val repo = object : DiaryRepository by backing {
            override suspend fun updatePortion(entryId: String, grams: Double): DiaryEntry { awaitCancellation() }
        }
        val operations = OperationStatus(); val vm = vm(repo, operations)
        val store = ViewModelStore().apply { put("diary", vm) }
        try {
            vm.edit(entry.id); vm.savePortion(); assertTrue(operations.busy.value)
            store.clear(); runCurrent()
            assertFalse(operations.busy.value); assertNull(vm.effect.value)
        } finally { store.clear(); runCurrent(); Dispatchers.resetMain() }
    }
}
