package dev.kbzhu

import dev.kbzhu.presentation.formatting.formatCalories
import dev.kbzhu.presentation.formatting.formatGrams
import kotlin.test.Test
import kotlin.test.assertEquals

class NutritionFormattingTest {
    @Test fun gramsUseOneDisplayDecimalAndRussianSeparator() {
        assertEquals("0", formatGrams(0.0))
        assertEquals("100", formatGrams(100.0))
        assertEquals("37,5", formatGrams(37.54321))
        assertEquals("106,8", formatGrams(106.80000000000001))
        assertEquals("0", formatGrams(0.00000001))
    }

    @Test fun caloriesKeepTheExistingWholeNumberDisplayPolicy() {
        assertEquals("0", formatCalories(0.0))
        assertEquals("46", formatCalories(46.125))
        assertEquals("92", formatCalories(92.25))
        assertEquals("126", formatCalories(125.5))
        assertEquals("2136", formatCalories(2136.0))
    }
}
