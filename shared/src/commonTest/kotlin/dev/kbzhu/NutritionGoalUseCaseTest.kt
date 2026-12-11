package dev.kbzhu

import dev.kbzhu.domain.model.*
import dev.kbzhu.domain.repository.*
import dev.kbzhu.domain.usecase.*
import dev.kbzhu.fakes.InMemoryDiaryRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlin.test.*

class NutritionGoalUseCaseTest {
    private val profile = UserProfile(30, Sex.Male, 180.0, 80.0, ActivityLevel.Sedentary, WeightGoal.Maintain)
    private val manual = Nutrition(1900.125, 120.123456789, 60.007, 200.99999)

    @Test fun calculationUseCasesKeepReferenceValuesAndFullPortionPrecision() {
        val daily = CalculateDailyNutritionUseCase()(profile)
        assertEquals(2136.0, daily.calories, 1e-12)
        assertEquals(106.8, daily.protein, 1e-12)
        assertEquals(71.2, daily.fat, 1e-12)
        assertEquals(267.0, daily.carbs, 1e-12)
        val portion = CalculatePortionNutritionUseCase()(Nutrition(200.0, 10.0, 5.0, 20.0), 37.54321)
        assertEquals(75.08642, portion.calories, 1e-12)
        assertEquals(3.754321, portion.protein, 1e-12)
        assertEquals(1.8771605, portion.fat, 1e-12)
        assertEquals(7.508642, portion.carbs, 1e-12)
        assertFailsWith<IllegalArgumentException> { CalculatePortionNutritionUseCase()(Nutrition.Zero, 0.0) }
    }

    @Test fun manualEnergyStaysIndependentAndSwitchingModesRetainsTheSavedProfile() = runTest {
        val repo = InMemoryDiaryRepository()
        val save = SaveNutritionGoalsUseCase(repo)
        save(profile, null)
        val calculated = repo.data.value.target
        save(repo.data.value.profile, manual)
        assertEquals(profile, repo.data.value.profile)
        assertEquals(manual, repo.data.value.target)
        assertEquals(manual, repo.data.value.manualTarget)
        assertNotEquals(manual.calories, manual.protein * 4 + manual.fat * 9 + manual.carbs * 4)
        save(repo.data.value.profile, null)
        assertEquals(profile, repo.data.value.profile)
        assertNull(repo.data.value.manualTarget)
        assertEquals(calculated, repo.data.value.target)
    }

    @Test fun invalidSettingsAreRejectedBeforeWritingButManualGoalsAllowAnOutOfRangeEstimate() = runTest {
        val backing = InMemoryDiaryRepository()
        var calls = 0
        val repo = object : DiaryRepository by backing {
            override suspend fun saveGoals(profile: UserProfile?, manualTarget: Nutrition?) {
                calls++
                backing.saveGoals(profile, manualTarget)
            }
        }
        val save = SaveNutritionGoalsUseCase(repo)
        val highEstimate = UserProfile(18, Sex.Male, 250.0, 350.0, ActivityLevel.VeryHigh, WeightGoal.Gain)
        assertFailsWith<IllegalArgumentException> { CalculateDailyNutritionUseCase()(highEstimate) }
        assertFailsWith<DiaryRepositoryException.InvalidInput> { save(null, null) }
        assertFailsWith<DiaryRepositoryException.InvalidInput> { save(profile, Nutrition(799.0, 100.0, 60.0, 200.0)) }
        assertFailsWith<DiaryRepositoryException.InvalidInput> { save(profile, Nutrition(1900.0, 0.0, 0.0, 0.0)) }
        assertFailsWith<DiaryRepositoryException.InvalidInput> { save(highEstimate, null) }
        assertEquals(0, calls)
        assertEquals(DiarySnapshot(), repo.data.value)
        save(highEstimate, manual)
        assertEquals(1, calls)
        assertEquals(highEstimate, repo.data.value.profile)
        assertEquals(manual, repo.data.value.target)
    }

    @Test fun manualGoalsDoNotRequireCreatingAProfile() = runTest {
        val repo = InMemoryDiaryRepository()
        SaveNutritionGoalsUseCase(repo)(null, manual)
        assertNull(repo.data.value.profile)
        assertEquals(manual, repo.data.value.target)
    }

    @Test fun writeFailureAndCancellationPropagateWithoutChangingGoals() = runTest {
        val backing = InMemoryDiaryRepository(DiarySnapshot(profile = profile))
        val before = backing.data.value
        val failure = DiaryRepositoryException.WriteFailure(IllegalStateException("Full"))
        var error: Exception = failure
        var calls = 0
        val repo = object : DiaryRepository by backing {
            override suspend fun saveGoals(profile: UserProfile?, manualTarget: Nutrition?) {
                calls++
                throw error
            }
        }
        val save = SaveNutritionGoalsUseCase(repo)
        assertSame(failure, assertFailsWith<DiaryRepositoryException.WriteFailure> { save(profile, manual) })
        val cancellation = CancellationException("Cancelled")
        error = cancellation
        assertSame(cancellation, assertFailsWith<CancellationException> { save(profile, manual) })
        assertEquals(2, calls)
        assertEquals(before, repo.data.value)
    }
}
