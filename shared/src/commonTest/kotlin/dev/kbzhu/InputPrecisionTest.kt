package dev.kbzhu

import dev.kbzhu.presentation.formatting.formatEditableNumber
import dev.kbzhu.presentation.input.parseDecimalInput
import kotlin.test.*

class InputPrecisionTest {
    @Test fun editingAnExistingValueDoesNotRoundOrIntroduceUnsupportedExponents() {
        for (value in listOf(0.0, 1000.0, 37.54321, 0.00000001, 1.23456789012345)) {
            assertEquals(value, parseDecimalInput(formatEditableNumber(value)))
        }
    }
}
