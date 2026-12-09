package dev.kbzhu

import dev.kbzhu.resources.*
import dev.kbzhu.domain.validation.FoodLimits
import dev.kbzhu.domain.validation.PortionLimits
import dev.kbzhu.domain.validation.ProfileLimits
import dev.kbzhu.domain.validation.TargetLimits
import kotlinx.coroutines.test.runTest
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.getStringArray
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class UiResourcesTest {
    @Test fun nutritionTemplatesPreserveNumbersAndPercentSigns() = runTest {
        assertEquals("72%", getString(Res.string.percent_amount, 72))
        assertEquals("72% суточной нормы калорий", getString(Res.string.calorie_progress_description, 72))
        assertEquals("37,5 г", getString(Res.string.grams_amount, "37,5"))
        assertEquals("Б 3,8 · Ж 1,9 · У 7,5 г", getString(Res.string.macro_summary, "3,8", "1,9", "7,5"))
    }

    @Test fun russianCalendarResourcesIncludeEveryMonthAndMondayFirstWeek() = runTest {
        val months = getStringArray(Res.array.month_days)
        assertEquals(12, months.size)
        assertEquals("5 декабря 2026 г.", getString(Res.string.date_label, 5, months[11], 2026))
        assertEquals(listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс"), getStringArray(Res.array.weekdays))
    }

    @Test fun displayedLimitsAgreeWithDomainRules() = runTest {
        val age = getString(Res.string.age_input)
        assertTrue(age.contains("${ProfileLimits.MIN_AGE_YEARS}–${ProfileLimits.MAX_AGE_YEARS}"))
        val profile = getString(Res.string.profile_limits_hint)
        assertTrue(profile.contains("${ProfileLimits.MIN_HEIGHT_CM.toInt()}–${ProfileLimits.MAX_HEIGHT_CM.toInt()}"))
        assertTrue(profile.contains("${ProfileLimits.MIN_WEIGHT_KG.toInt()}–${ProfileLimits.MAX_WEIGHT_KG.toInt()}"))
        val food = getString(Res.string.food_limits_hint)
        assertTrue(food.contains("0–${FoodLimits.MAX_CALORIES_PER_100G.toInt()}"))
        assertTrue(food.contains("до ${FoodLimits.MAX_TOTAL_MACROS_GRAMS.toInt()} г"))
        assertTrue(getString(Res.string.error_food_name).contains("до ${FoodLimits.MAX_NAME_LENGTH} символов"))
        val target = getString(Res.string.goals_limits_hint)
        assertTrue(target.contains("${TargetLimits.MIN_CALORIES.toInt()}–${TargetLimits.MAX_CALORIES.toInt()} ккал"))
        assertTrue(target.contains("0–${TargetLimits.MAX_MACRO_GRAMS.toInt()} г"))
        assertTrue(getString(Res.string.error_portion).contains("не больше ${PortionLimits.MAX_MASS_GRAMS.toInt()} г"))
    }
}
