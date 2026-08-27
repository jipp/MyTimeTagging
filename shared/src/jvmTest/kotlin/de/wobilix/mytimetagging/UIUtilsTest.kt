package de.wobilix.mytimetagging

import kotlin.test.Test
import kotlin.test.assertEquals

class UIUtilsTest {

    @Test
    fun formatCountWholeNumber() {
        assertEquals("1", formatCount(1.0))
        assertEquals("5", formatCount(5.0))
        assertEquals("0", formatCount(0.0))
    }

    @Test
    fun formatCountDecimal() {
        assertEquals("1.5", formatCount(1.5))
        assertEquals("0.5", formatCount(0.5))
        assertEquals("2.75", formatCount(2.75))
    }

    @Test
    fun formatCountRounding() {
        // formatCount just converts to String or Int.String, no explicit rounding logic in it
        assertEquals("1.3333333333333333", formatCount(4.0 / 3.0))
    }
}
