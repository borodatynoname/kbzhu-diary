package dev.kbzhu

import androidx.lifecycle.ViewModelStore
import dev.kbzhu.domain.model.*
import dev.kbzhu.domain.repository.*
import dev.kbzhu.domain.usecase.*
import dev.kbzhu.fakes.InMemoryDiaryRepository
import dev.kbzhu.presentation.input.*
import dev.kbzhu.presentation.operation.OperationStatus
import dev.kbzhu.presentation.profile.*
import dev.kbzhu.resources.*
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelTest {
    private fun createVm(repo: DiaryRepository, status: OperationStatus = OperationStatus()) = ProfileViewModel(
        ObserveDiaryUseCase(repo), CalculateDailyNutritionUseCase(), SaveNutritionGoalsUseCase(repo), status)
    private fun calculated(vm: ProfileViewModel) {
        vm.sex(Sex.Male); vm.text(ProfileTextField.Age, "30"); vm.text(ProfileTextField.Height, "180"); vm.text(ProfileTextField.Weight, "80")
    }
    private fun manual(vm: ProfileViewModel) {
        vm.manual(true)
        listOf("1900,125", "120,123456789", "60,007", "200,99999").forEachIndexed { index, text -> vm.nutrition(NutritionField.entries[index], text) }
    }

    @Test fun calculatedAndManualGoalsKeepPrecisionAndTheSavedProfile() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val repo = InMemoryDiaryRepository(); val vm = createVm(repo); val store = ViewModelStore().apply { put("profile", vm) }
        try {
            vm.save(); assertEquals(Res.string.error_profile, vm.state.value.error)
            calculated(vm); assertEquals(2136.0, vm.state.value.estimate!!.calories)
            vm.save(); runCurrent(); assertTrue(vm.state.value.saved)
            val profile = repo.data.value.profile
            manual(vm); vm.save(); runCurrent()
            assertTrue(vm.state.value.saved); assertEquals(profile, repo.data.value.profile)
            assertEquals(1900.125, repo.data.value.target!!.calories)
            assertEquals("120,123456789", vm.state.value.form.nutrition.protein)
            vm.manual(false); vm.save(); runCurrent()
            assertNull(repo.data.value.manualTarget); assertEquals(2136.0, repo.data.value.target!!.calories)
        } finally { store.clear(); runCurrent(); Dispatchers.resetMain() }
    }

    @Test fun existingExactValuesAndUnsavedEditsSurviveRepositoryUpdates() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val profile = UserProfile(30, Sex.Male, 180.25, 80.125, ActivityLevel.Light, WeightGoal.Gain)
        val target = Nutrition(2200.125, 120.123456789, 60.007, 240.99999)
        val repo = InMemoryDiaryRepository(DiarySnapshot(profile = profile, manualTarget = target))
        val vm = createVm(repo); val store = ViewModelStore().apply { put("profile", vm) }
        try {
            assertEquals("180,25", vm.state.value.form.height)
            assertEquals("80,125", vm.state.value.form.weight)
            assertEquals("2200,125", vm.state.value.form.nutrition.calories)
            vm.text(ProfileTextField.Age, "31")
            repo.saveFood(name = "Oats", nutrition = Nutrition.Zero); runCurrent()
            assertEquals("31", vm.state.value.form.age)
            repo.saveGoals(profile, Nutrition(2300.0, 100.0, 60.0, 200.0)); runCurrent()
            assertEquals("31", vm.state.value.form.age)
            assertEquals("120,123456789", vm.state.value.form.nutrition.protein)
        } finally { store.clear(); runCurrent(); Dispatchers.resetMain() }
    }

    @Test fun failedSaveKeepsInputsAndPendingOrRepeatedSuccessIsNotDuplicated() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val backing = InMemoryDiaryRepository(); var calls = 0; var fail = true; val gate = CompletableDeferred<Unit>()
        val repo = object : DiaryRepository by backing {
            override suspend fun saveGoals(profile: UserProfile?, manualTarget: Nutrition?) {
                calls++; gate.await(); if (fail) throw DiaryRepositoryException.WriteFailure(IllegalStateException())
                backing.saveGoals(profile, manualTarget)
            }
        }
        val vm = createVm(repo); val store = ViewModelStore().apply { put("profile", vm) }
        try {
            manual(vm); vm.save(); vm.save(); vm.nutrition(NutritionField.Calories, "999")
            assertEquals(1, calls); assertEquals("1900,125", vm.state.value.form.nutrition.calories)
            gate.complete(Unit); runCurrent()
            assertFalse(vm.state.value.saved); assertEquals(Res.string.save_error, vm.effect.value!!.message)
            fail = false; vm.save(); runCurrent(); vm.save()
            assertEquals(2, calls); assertTrue(vm.state.value.saved)
        } finally { store.clear(); runCurrent(); Dispatchers.resetMain() }
    }

    @Test fun boundsAndManualEnergyAreValidatedWithoutRequiringAValidCalculatedTarget() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val repo = InMemoryDiaryRepository(); val vm = createVm(repo); val store = ViewModelStore().apply { put("profile", vm) }
        try {
            calculated(vm); vm.text(ProfileTextField.Age, "17"); vm.save()
            assertEquals(Res.string.error_profile, vm.state.value.error)
            vm.text(ProfileTextField.Age, "18"); vm.text(ProfileTextField.Height, "250"); vm.text(ProfileTextField.Weight, "350")
            vm.activity(ActivityLevel.VeryHigh); vm.goal(WeightGoal.Gain); vm.save()
            assertEquals(Res.string.error_estimated_target, vm.state.value.error)
            manual(vm); vm.nutrition(NutritionField.Calories, "799"); vm.save()
            assertEquals(Res.string.error_manual_goals, vm.state.value.error)
            vm.nutrition(NutritionField.Calories, "1900,125"); vm.save(); runCurrent()
            assertEquals(1900.125, repo.data.value.target!!.calories); assertNull(repo.data.value.profile)
        } finally { store.clear(); runCurrent(); Dispatchers.resetMain() }
    }

    @Test fun cancellingTheOwnerDoesNotProduceAFailureNoticeOrHoldTheSessionGuard() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val backing = InMemoryDiaryRepository(); val status = OperationStatus()
        val repo = object : DiaryRepository by backing {
            override suspend fun saveGoals(profile: UserProfile?, manualTarget: Nutrition?) { awaitCancellation() }
        }
        val vm = createVm(repo, status); val store = ViewModelStore().apply { put("profile", vm) }
        try {
            manual(vm); vm.save(); assertTrue(status.busy.value)
            store.clear(); runCurrent(); assertFalse(status.busy.value); assertNull(vm.effect.value)
        } finally { store.clear(); runCurrent(); Dispatchers.resetMain() }
    }
}
