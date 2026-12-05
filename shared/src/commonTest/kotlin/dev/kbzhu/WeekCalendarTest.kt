package dev.kbzhu

import dev.kbzhu.ui.weekStart
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class WeekCalendarTest {
    @Test fun weeksStartOnMondayAcrossYearBoundaries() {
        assertEquals(LocalDate(2026, 12, 28), weekStart(LocalDate(2027, 1, 3)))
        assertEquals(LocalDate(2026, 12, 28), weekStart(LocalDate(2026, 12, 28)))
        assertEquals(LocalDate(2027, 1, 4), weekStart(LocalDate(2027, 1, 4)))
    }
}
