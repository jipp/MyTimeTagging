package de.wobilix.mytimetagging

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ActionNormalizationTest {

    @Test
    fun normalizeClockIn() {
        assertEquals(Action.CLOCK_IN, Action.normalize("clock-in"))
        assertEquals(Action.CLOCK_IN, Action.normalize("CLOCKIN"))
        assertEquals(Action.CLOCK_IN, Action.normalize("check-in"))
        assertEquals(Action.CLOCK_IN, Action.normalize("CHECKIN"))
    }

    @Test
    fun normalizeClockOut() {
        assertEquals(Action.CLOCK_OUT, Action.normalize("clock-out"))
        assertEquals(Action.CLOCK_OUT, Action.normalize("CLOCKOUT"))
        assertEquals(Action.CLOCK_OUT, Action.normalize("check-out"))
        assertEquals(Action.CLOCK_OUT, Action.normalize("CHECKOUT"))
    }

    @Test
    fun normalizeOnCall() {
        assertEquals(Action.ONCL, Action.normalize("oncl"))
        assertEquals(Action.ONCL, Action.normalize("ON-CALL"))
    }

    @Test
    fun normalizeIllness() {
        assertEquals(Action.ILL, Action.normalize("ill"))
        assertEquals(Action.ILL, Action.normalize("SICK"))
    }

    @Test
    fun normalizeVacation() {
        assertEquals(Action.VAC, Action.normalize("vac"))
        assertEquals(Action.VAC, Action.normalize("VACATION"))
    }

    @Test
    fun normalizeFlex() {
        assertEquals(Action.FLX, Action.normalize("flx"))
        assertEquals(Action.FLX, Action.normalize("FLEX"))
    }

    @Test
    fun normalizeTravel() {
        assertEquals(Action.TRAV_IN, Action.normalize("trav-in"))
        assertEquals(Action.TRAV_OUT, Action.normalize("trav-out"))
    }

    @Test
    fun normalizeToggles() {
        assertEquals(Action.CLOCK_TOGGLE, Action.normalize("clock"))
        assertEquals(Action.CLOCK_TOGGLE, Action.normalize("TOGGLE-CLOCK"))
        assertEquals(Action.CLOCK_TOGGLE, Action.normalize("check"))
        assertEquals(Action.TRAV_TOGGLE, Action.normalize("travel"))
        assertEquals(Action.TRAV_TOGGLE, Action.normalize("trav"))
        assertEquals(Action.TRAV_TOGGLE, Action.normalize("TOGGLE-TRAVEL"))
    }

    @Test
    fun normalizeExport() {
        assertEquals("export", Action.normalize("export"))
        assertEquals("export", Action.normalize("EXPORT"))
    }

    @Test
    fun normalizeInvalid() {
        assertNull(Action.normalize("invalid"))
        assertNull(Action.normalize(""))
    }

    @Test
    fun normalizeFallbackMatchesConstant() {
        // Test that it falls back to matching constants if not in the when block
        assertEquals(Action.CLOCK_IN, Action.normalize(Action.CLOCK_IN))
        assertEquals(Action.CLOCK_OUT, Action.normalize(Action.CLOCK_OUT))
    }
}
