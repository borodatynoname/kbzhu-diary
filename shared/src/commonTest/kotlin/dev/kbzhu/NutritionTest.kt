package dev.kbzhu

import dev.kbzhu.domain.calculation.estimateTarget
import dev.kbzhu.domain.model.ActivityLevel
import dev.kbzhu.domain.model.Nutrition
import dev.kbzhu.domain.model.Sex
import dev.kbzhu.domain.model.UserProfile
import dev.kbzhu.domain.model.WeightGoal
import dev.kbzhu.domain.parseDecimal

import kotlin.test.*

class NutritionTest {
    private val male = UserProfile(30, Sex.Male, 180.0, 80.0, ActivityLevel.Sedentary, WeightGoal.Maintain)

    @Test fun mifflinMaleUsesKgCmAndYears() {
        val result = estimateTarget(male)
        assertEquals(2136.0, result.calories, 0.000001)
        assertEquals(106.8, result.protein, 0.000001)
        assertEquals(71.2, result.fat, 0.000001)
        assertEquals(267.0, result.carbs, 0.000001)
    }

    @Test fun mifflinFemaleAndGoalFactors() {
        val female = male.copy(sex = Sex.Female, activity = ActivityLevel.Moderate, goal = WeightGoal.Lose)
        assertEquals(1614 * 1.55 * 0.85, estimateTarget(female).calories, 0.000001)
        assertEquals(2136 * 1.1, estimateTarget(male.copy(goal = WeightGoal.Gain)).calories, 0.000001)
    }

    @Test fun defaultMacrosPreserveEnergy() {
        for (activity in ActivityLevel.entries) for (goal in WeightGoal.entries) {
            val result = estimateTarget(male.copy(activity = activity, goal = goal))
            assertEquals(result.calories, 4 * result.protein + 9 * result.fat + 4 * result.carbs, 0.000001)
        }
    }

    @Test fun portionsKeepPrecisionAndLabelCalories() {
        val label = Nutrition(123.0, 7.3, 2.8, 15.1).validateFood()
        val portion = label.portion(37.5)
        assertEquals(46.125, portion.calories, 0.000001)
        assertEquals(2.7375, portion.protein, 0.000001)
        val total = portion + portion
        assertEquals(92.25, total.calories, 0.000001)
        assertEquals(label, label.portion(100.0))
    }

    @Test fun zeroMacroFoodsAndManualInconsistentLabelEnergyAreAllowed() {
        Nutrition.Zero.validateFood()
        Nutrition(2200.0, 120.0, 60.0, 240.0).validateTarget()
    }

    @Test fun rejectInvalidProfileBoundaries() {
        assertFailsWith<IllegalArgumentException> { male.copy(age = 17) }
        assertFailsWith<IllegalArgumentException> { male.copy(heightCm = Double.NaN) }
        assertFailsWith<IllegalArgumentException> { male.copy(weightKg = 351.0) }
        male.copy(age = 18, heightCm = 100.0, weightKg = 30.0)
        male.copy(age = 100, heightCm = 250.0, weightKg = 350.0)
    }

    @Test fun rejectInvalidNutritionAndPortions() {
        for (value in listOf(-1.0, Double.NaN, Double.POSITIVE_INFINITY)) {
            assertFailsWith<IllegalArgumentException> { Nutrition(value, 0.0, 0.0, 0.0) }
            assertFailsWith<IllegalArgumentException> { Nutrition.Zero.portion(value) }
        }
        for (grams in listOf(0.0, 5000.1)) {
            assertFailsWith<IllegalArgumentException> { Nutrition.Zero.portion(grams) }
        }
        assertFailsWith<IllegalArgumentException> { Nutrition(1001.0, 0.0, 0.0, 0.0).validateFood() }
        assertFailsWith<IllegalArgumentException> { Nutrition(500.0, 40.0, 40.0, 30.0).validateFood() }
        assertFailsWith<IllegalArgumentException> { Nutrition.Zero.validateTarget() }
        assertFailsWith<IllegalArgumentException> { Nutrition(799.0, 10.0, 10.0, 10.0).validateTarget() }
    }

    @Test fun tooLowEstimateRequiresManualTarget() {
        assertFailsWith<IllegalArgumentException> {
            estimateTarget(UserProfile(100, Sex.Female, 100.0, 30.0, ActivityLevel.Sedentary, WeightGoal.Lose))
        }
    }

    @Test fun decimalParserAcceptsLocaleAndRejectsAmbiguousValues() {
        assertEquals(12.5, parseDecimal(" 12,5 "))
        assertEquals(12.5, parseDecimal("12.5"))
        assertEquals(0.0, parseDecimal("0"))
        for (text in listOf("", "NaN", "Infinity", "-1", "+1", "1e3", "1,2.3", "1 000", ".5")) {
            assertNull(parseDecimal(text), text)
        }
    }
}
