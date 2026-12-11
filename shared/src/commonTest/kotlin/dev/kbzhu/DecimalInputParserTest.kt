package dev.kbzhu

import dev.kbzhu.presentation.input.parseDecimalInput
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DecimalInputParserTest {
    @Test fun acceptsUnsignedDecimalsWithCommaOrDot() {
        assertEquals(12.5, parseDecimalInput(" 12,5 "))
        assertEquals(12.5, parseDecimalInput("12.5"))
        assertEquals(0.0, parseDecimalInput("0"))
        assertEquals(0.00000001, parseDecimalInput("0,00000001"))
    }

    @Test fun rejectsAmbiguousNonFiniteAndUnsupportedInput() {
        for (text in listOf(
            "", "NaN", "Infinity", "-1", "+1", "1e3", "1,2.3", "1 000", ".5", "5.", "5,", "1..2", "9".repeat(400),
        )) assertNull(parseDecimalInput(text), text)
    }
}
