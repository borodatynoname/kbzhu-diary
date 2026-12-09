package dev.kbzhu

import dev.kbzhu.domain.model.ActivityLevel
import dev.kbzhu.domain.model.Nutrition
import dev.kbzhu.domain.model.Sex
import dev.kbzhu.domain.model.UserProfile
import dev.kbzhu.domain.model.WeightGoal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class BusinessRulesTest {
    private val profile = UserProfile(30, Sex.Male, 180.0, 80.0, ActivityLevel.Sedentary, WeightGoal.Maintain)

    @Test fun profileLimitsAreInclusiveAndRejectAdjacentValues() {
        profile.copy(age = 18, heightCm = 100.0, weightKg = 30.0)
        profile.copy(age = 100, heightCm = 250.0, weightKg = 350.0)
        for (age in listOf(17, 101)) {
            assertFailsWith<IllegalArgumentException> { profile.copy(age = age) }
        }
        for (height in listOf(99.999, 250.001, Double.NaN, Double.POSITIVE_INFINITY)) {
            assertFailsWith<IllegalArgumentException> { profile.copy(heightCm = height) }
        }
        for (weight in listOf(29.999, 350.001, Double.NaN, Double.POSITIVE_INFINITY)) {
            assertFailsWith<IllegalArgumentException> { profile.copy(weightKg = weight) }
        }
    }

    @Test fun foodLabelsRetainTheirLimitsAndFloatingPointTolerance() {
        Nutrition(1000.0, 0.0, 0.0, 100.0).validateFood()
        Nutrition(0.0, 100.000001, 0.0, 0.0).validateFood()
        assertFailsWith<IllegalArgumentException> { Nutrition(1000.001, 0.0, 0.0, 0.0).validateFood() }
        assertFailsWith<IllegalArgumentException> { Nutrition(0.0, 100.000002, 0.0, 0.0).validateFood() }
    }

    @Test fun manualTargetLimitsRemainIndependentFromMacroEnergy() {
        Nutrition(800.0, 1500.0, 0.0, 0.0).validateTarget()
        Nutrition(10000.0, 0.0, 1500.0, 1500.0).validateTarget()
        for (calories in listOf(799.999, 10000.001)) {
            assertFailsWith<IllegalArgumentException> { Nutrition(calories, 1.0, 0.0, 0.0).validateTarget() }
        }
        for (value in listOf(
            Nutrition(800.0, 1500.001, 0.0, 0.0),
            Nutrition(800.0, 0.0, 1500.001, 0.0),
            Nutrition(800.0, 0.0, 0.0, 1500.001),
        )) assertFailsWith<IllegalArgumentException> { value.validateTarget() }
    }

    @Test fun portionsRetainReferenceMassAndPositiveFractionalSupport() {
        val label = Nutrition(123.0, 7.3, 2.8, 15.1)
        assertEquals(label, label.portion(100.0))
        assertEquals(6150.0, label.portion(5000.0).calories)
        assertTrue(label.portion(0.000001).calories > 0)
        for (grams in listOf(0.0, 5000.001)) {
            assertFailsWith<IllegalArgumentException> { label.portion(grams) }
        }
    }

    @Test fun activityAndWeightGoalMultipliersKeepTheirBaselineValues() {
        assertEquals(listOf(1.2, 1.375, 1.55, 1.725, 1.9), ActivityLevel.entries.map { it.multiplier })
        assertEquals(listOf(0.85, 1.0, 1.1), WeightGoal.entries.map { it.multiplier })
    }
}
