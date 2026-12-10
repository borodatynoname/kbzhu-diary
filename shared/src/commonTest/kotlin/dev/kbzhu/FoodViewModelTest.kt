package dev.kbzhu

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelStore
import dev.kbzhu.domain.model.*
import dev.kbzhu.domain.repository.*
import dev.kbzhu.domain.time.DateSource
import dev.kbzhu.domain.usecase.*
import dev.kbzhu.fakes.InMemoryDiaryRepository
import dev.kbzhu.presentation.app.AppViewModel
import dev.kbzhu.presentation.food.*
import dev.kbzhu.presentation.input.*
import dev.kbzhu.presentation.navigation.AddFoodSession
import dev.kbzhu.presentation.operation.*
import dev.kbzhu.resources.*
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import kotlinx.datetime.LocalDate
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class FoodViewModelTest {
    private val date = LocalDate(2026, 12, 5)
    private val label = Nutrition(200.0, 10.0, 5.0, 20.0)
    private fun createVm(repo: DiaryRepository, root: SavedStateHandle = SavedStateHandle(), operations: OperationStatus = OperationStatus(), id: Long = 1) = FoodViewModel(
        ObserveDiaryUseCase(repo), SaveFoodUseCase(repo), DeleteFoodUseCase(repo), AddDiaryEntryUseCase(repo),
        CalculatePortionNutritionUseCase(), operations, AddFoodSession(id, date), FoodDraftPersistence(root, id))
    private fun fill(vm: FoodViewModel) {
        vm.setName("Oats")
        listOf("200", "10", "5", "20").forEachIndexed { index, text -> vm.setNutrition(NutritionField.entries[index], text) }
    }

    @Test fun failedPortionRetryUsesTheReturnedIdentityWithoutCreatingAnotherFood() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val backing = InMemoryDiaryRepository(); var foodSaves = 0; var entrySaves = 0; var fail = true
        val repo = object : DiaryRepository by backing {
            override suspend fun saveFood(id: String?, name: String, nutrition: Nutrition): Food { foodSaves++; return backing.saveFood(id, name, nutrition) }
            override suspend fun addEntry(foodId: String, date: LocalDate, grams: Double): DiaryEntry {
                entrySaves++; if (fail) throw DiaryRepositoryException.WriteFailure(IllegalStateException())
                return backing.addEntry(foodId, date, grams)
            }
        }
        val vm = createVm(repo); val store = ViewModelStore().apply { put("food", vm) }
        try {
            vm.saveNewFood(); assertEquals(Res.string.error_food_name, vm.state.value.newFood.error)
            fill(vm); vm.saveNewFood(); runCurrent()
            val id = assertNotNull(vm.state.value.selectedId)
            assertEquals(backing.data.value.foods.single().id, id)
            vm.setGrams("0"); vm.addSelected(); assertEquals(0, entrySaves)
            vm.setGrams("37,54321"); vm.addSelected(); runCurrent()
            assertEquals(Res.string.save_error, vm.effect.value!!.message)
            assertEquals(id, vm.state.value.selectedId)
            assertEquals("37,54321", vm.state.value.grams)
            fail = false; vm.addSelected(); runCurrent(); vm.addSelected()
            assertEquals(1, foodSaves); assertEquals(2, entrySaves)
            val entry = backing.data.value.entries.single()
            assertEquals(date, entry.date); assertEquals(37.54321, entry.grams)
            assertTrue(vm.state.value.completed)
        } finally { store.clear(); runCurrent(); Dispatchers.resetMain() }
    }

    @Test fun pendingCreateRejectsDuplicateEventsAndDoesNotMutateTheSubmittedDraft() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val backing = InMemoryDiaryRepository(); var calls = 0; val gate = CompletableDeferred<Unit>()
        val repo = object : DiaryRepository by backing {
            override suspend fun saveFood(id: String?, name: String, nutrition: Nutrition): Food { calls++; gate.await(); return backing.saveFood(id, name, nutrition) }
        }
        val vm = createVm(repo); val store = ViewModelStore().apply { put("food", vm) }
        try {
            fill(vm); vm.saveNewFood(); vm.saveNewFood(); vm.setName("Unexpected edit")
            assertEquals(1, calls); assertEquals("Oats", vm.state.value.newFood.name)
            gate.complete(Unit); runCurrent(); vm.saveNewFood()
            assertEquals(1, calls); assertEquals(FoodInputMode.Library, vm.state.value.mode)
            assertEquals(FoodFormState(), vm.state.value.newFood)
        } finally { store.clear(); runCurrent(); Dispatchers.resetMain() }
    }

    @Test fun searchEditDeleteAndFailedDeletionKeepHistoricalNutrition() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val backing = InMemoryDiaryRepository(); val food = backing.saveFood(name = "Oats", nutrition = label)
        backing.saveFood(name = "Rice", nutrition = Nutrition.Zero)
        val historical = backing.addEntry(food.id, date, 37.5)
        var fail = true; var deletes = 0
        val repo = object : DiaryRepository by backing {
            override suspend fun deleteFood(id: String) { deletes++; if (fail) throw DiaryRepositoryException.WriteFailure(IllegalStateException()); backing.deleteFood(id) }
        }
        val vm = createVm(repo); val store = ViewModelStore().apply { put("food", vm) }
        try {
            vm.setSearch("oA"); assertEquals(listOf(food), vm.state.value.foods)
            vm.editFood(food.id); vm.editName("Edited oats"); vm.editNutrition(NutritionField.Calories, "123,456789"); vm.saveEdit(); runCurrent()
            assertNull(vm.state.value.editing)
            assertEquals(123.456789, backing.data.value.foods.first { it.id == food.id }.per100g.calories)
            vm.requestDelete(food.id); vm.confirmDelete(); runCurrent(); assertNotNull(vm.state.value.deleting)
            fail = false; vm.confirmDelete(); runCurrent(); vm.confirmDelete()
            assertEquals(2, deletes); assertNull(vm.state.value.deleting)
            assertEquals(listOf(historical), backing.data.value.entries)
        } finally { store.clear(); runCurrent(); Dispatchers.resetMain() }
    }

    @Test fun perVisitOwnerRetainsExactTextAndClearsItWhenTheVisitCloses() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val root = SavedStateHandle(); val repo = InMemoryDiaryRepository()
        val app = AppViewModel(LoadDiaryUseCase { repo }, DateSource { date }, root)
        val appStore = ViewModelStore().apply { put("app", app) }
        try {
            app.openAddFood(); val visit = app.state.value.navigation.addFood!!
            val owner = app.addFoodOwner(visit.id)
            val vm = createVm(repo, root, id = visit.id); owner.viewModelStore.put("food", vm)
            vm.setName("Exact draft"); vm.setNutrition(NutritionField.Calories, "54,321000001")
            assertSame(owner, app.addFoodOwner(visit.id))
            assertEquals("54,321000001", app.foodDraftPersistence(visit.id).read()!!.form.nutrition.calories)
            app.closeAddFood(); assertTrue(owner.viewModelStore.keys().isEmpty())
            assertNull(app.foodDraftPersistence(visit.id).read())
            app.openAddFood(); val next = app.state.value.navigation.addFood!!
            val newVm = createVm(repo, root, id = next.id); app.addFoodOwner(next.id).viewModelStore.put("food", newVm)
            assertNotEquals(visit.id, next.id); assertEquals(FoodFormState(), newVm.state.value.newFood)
        } finally { appStore.clear(); runCurrent(); Dispatchers.resetMain() }
    }

    @Test fun interruptedOperationsAreReviewedInsteadOfAutomaticallyReplayed() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val repo = InMemoryDiaryRepository(); val food = repo.saveFood(name = "Oats", nutrition = label)
        val root = SavedStateHandle(); val persistence = FoodDraftPersistence(root, 1)
        persistence.write(StoredFoodDraft(FoodInputMode.Create, FoodFormState("Oats"), null, "100", "", pendingCreate = true))
        val create = createVm(repo, root); val first = ViewModelStore().apply { put("food", create) }
        var second: ViewModelStore? = null
        try {
            assertEquals(FoodInputMode.Library, create.state.value.mode)
            assertEquals(Res.string.interrupted_food_save, create.effect.value!!.message)
            assertEquals(1, repo.data.value.foods.size)
            first.clear()
            persistence.write(StoredFoodDraft(FoodInputMode.Library, FoodFormState(), food.id, "37,5", "", pendingEntry = true))
            val entry = createVm(repo, root); second = ViewModelStore().apply { put("food", entry) }
            entry.addSelected(); assertTrue(entry.state.value.completed)
            assertEquals(FeatureEffectAction.DiaryEntryAdded, entry.effect.value!!.action)
            assertEquals(Res.string.interrupted_diary_save, entry.effect.value!!.message)
            assertTrue(repo.data.value.entries.isEmpty())
        } finally { first.clear(); second?.clear(); runCurrent(); Dispatchers.resetMain() }
    }

    @Test fun ownerCancellationRetainsAnUncertainWriteCheckpointAndReleasesTheGuard() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val backing = InMemoryDiaryRepository(); var calls = 0
        val repo = object : DiaryRepository by backing {
            override suspend fun saveFood(id: String?, name: String, nutrition: Nutrition): Food { calls++; awaitCancellation() }
        }
        val root = SavedStateHandle(); val operations = OperationStatus(); val vm = createVm(repo, root, operations)
        val store = ViewModelStore().apply { put("food", vm) }
        var nextStore: ViewModelStore? = null
        try {
            fill(vm); vm.saveNewFood(); assertTrue(operations.busy.value)
            store.clear(); runCurrent(); assertFalse(operations.busy.value)
            assertTrue(FoodDraftPersistence(root, 1).read()!!.pendingCreate)
            val next = createVm(repo, root, operations); nextStore = ViewModelStore().apply { put("food", next) }
            assertEquals(FoodInputMode.Library, next.state.value.mode); assertEquals(1, calls)
        } finally { store.clear(); nextStore?.clear(); runCurrent(); Dispatchers.resetMain() }
    }
}
