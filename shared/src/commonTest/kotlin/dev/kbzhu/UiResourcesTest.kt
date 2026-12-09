package dev.kbzhu

import dev.kbzhu.resources.*
import kotlinx.coroutines.test.runTest
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.getStringArray
import kotlin.test.Test
import kotlin.test.assertEquals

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
}
