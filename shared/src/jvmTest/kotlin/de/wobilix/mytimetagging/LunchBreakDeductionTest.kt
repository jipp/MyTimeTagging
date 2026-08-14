package de.wobilix.mytimetagging

import de.wobilix.mytimetagging.db.TimeEntry
import kotlin.test.*

class LunchBreakDeductionTest {

    // Helper to create a TimeEntry with a specific timestamp
    private fun entry(id: Long, action: String, millis: Long) = TimeEntry(id, action, millis)

    // Helper to create a timestamp for a specific date/time
    private fun time(dateStr: String, hour: Int, minute: Int): Long {
        val dateMillis = parseDateToMillis(dateStr)!!
        return combineDateAndTime(dateMillis, hour, minute)
    }

    // --- calculateLunchOverlapMillis tests ---

    @Test
    fun noOverlap_sessionBeforeLunch() {
        // 08:00 - 11:00, no overlap with 12:00-12:45
        val session = TimeSession(
            clockIn = entry(1, "clock-in", time("2026-07-09", 8, 0)),
            clockOut = entry(2, "clock-out", time("2026-07-09", 11, 0))
        )
        assertEquals(0L, calculateLunchOverlapMillis(session))
    }

    @Test
    fun noOverlap_sessionAfterLunch() {
        // 13:00 - 17:00, no overlap with 12:00-12:45
        val session = TimeSession(
            clockIn = entry(1, "clock-in", time("2026-07-09", 13, 0)),
            clockOut = entry(2, "clock-out", time("2026-07-09", 17, 0))
        )
        assertEquals(0L, calculateLunchOverlapMillis(session))
    }

    @Test
    fun fullOverlap_sessionSpansEntireLunch() {
        // 08:00 - 17:00, full overlap with 12:00-12:45
        val session = TimeSession(
            clockIn = entry(1, "clock-in", time("2026-07-09", 8, 0)),
            clockOut = entry(2, "clock-out", time("2026-07-09", 17, 0))
        )
        // Full lunch is 45 minutes = 45 * 60 * 1000
        assertEquals(45 * 60 * 1000L, calculateLunchOverlapMillis(session))
    }

    @Test
    fun partialOverlap_sessionEndsInLunch() {
        // 08:00 - 12:30, partial overlap (12:00-12:30 = 30 min)
        val session = TimeSession(
            clockIn = entry(1, "clock-in", time("2026-07-09", 8, 0)),
            clockOut = entry(2, "clock-out", time("2026-07-09", 12, 30))
        )
        assertEquals(30 * 60 * 1000L, calculateLunchOverlapMillis(session))
    }

    @Test
    fun partialOverlap_sessionStartsInLunch() {
        // 12:15 - 17:00, partial overlap (12:15-12:45 = 30 min)
        val session = TimeSession(
            clockIn = entry(1, "clock-in", time("2026-07-09", 12, 15)),
            clockOut = entry(2, "clock-out", time("2026-07-09", 17, 0))
        )
        assertEquals(30 * 60 * 1000L, calculateLunchOverlapMillis(session))
    }

    @Test
    fun exactLunchSession() {
        // 12:00 - 12:45, exactly the lunch window
        val session = TimeSession(
            clockIn = entry(1, "clock-in", time("2026-07-09", 12, 0)),
            clockOut = entry(2, "clock-out", time("2026-07-09", 12, 45))
        )
        assertEquals(45 * 60 * 1000L, calculateLunchOverlapMillis(session))
    }

    @Test
    fun sessionInsideLunch() {
        // 12:10 - 12:30, entirely within lunch window (20 min overlap)
        val session = TimeSession(
            clockIn = entry(1, "clock-in", time("2026-07-09", 12, 10)),
            clockOut = entry(2, "clock-out", time("2026-07-09", 12, 30))
        )
        assertEquals(20 * 60 * 1000L, calculateLunchOverlapMillis(session))
    }

    @Test
    fun noOverlap_sessionEndExactlyAtLunchStart() {
        // 08:00 - 12:00, ends exactly at lunch start (no overlap)
        val session = TimeSession(
            clockIn = entry(1, "clock-in", time("2026-07-09", 8, 0)),
            clockOut = entry(2, "clock-out", time("2026-07-09", 12, 0))
        )
        assertEquals(0L, calculateLunchOverlapMillis(session))
    }

    @Test
    fun noOverlap_sessionStartsExactlyAtLunchEnd() {
        // 12:45 - 17:00, starts exactly at lunch end (no overlap)
        val session = TimeSession(
            clockIn = entry(1, "clock-in", time("2026-07-09", 12, 45)),
            clockOut = entry(2, "clock-out", time("2026-07-09", 17, 0))
        )
        assertEquals(0L, calculateLunchOverlapMillis(session))
    }

    @Test
    fun noOverlap_singleEntrySession() {
        // Single entry (ONCL/ILL/VAC) has no clock-in/out — overlap is 0
        val session = TimeSession(
            singleEntry = entry(1, "ONCL", time("2026-07-09", 12, 30))
        )
        assertEquals(0L, calculateLunchOverlapMillis(session))
    }

    @Test
    fun noOverlap_clockInOnly() {
        // Only clock-in, no clock-out
        val session = TimeSession(
            clockIn = entry(1, "clock-in", time("2026-07-09", 8, 0))
        )
        assertEquals(0L, calculateLunchOverlapMillis(session))
    }

    @Test
    fun noOverlap_weekendSaturday() {
        // 2026-07-11 is a Saturday — no lunch deduction even if session spans lunch
        val session = TimeSession(
            clockIn = entry(1, "clock-in", time("2026-07-11", 8, 0)),
            clockOut = entry(2, "clock-out", time("2026-07-11", 17, 0))
        )
        assertEquals(0L, calculateLunchOverlapMillis(session))
    }

    @Test
    fun noOverlap_weekendSunday() {
        // 2026-07-12 is a Sunday — no lunch deduction even if session spans lunch
        val session = TimeSession(
            clockIn = entry(1, "clock-in", time("2026-07-12", 8, 0)),
            clockOut = entry(2, "clock-out", time("2026-07-12", 17, 0))
        )
        assertEquals(0L, calculateLunchOverlapMillis(session))
    }

    @Test
    fun effectiveDuration_weekend_deductEnabled_noDeduction() {
        // Saturday 08:00-17:00 = 9h, deduct enabled but weekend → still 9h
        val session = TimeSession(
            clockIn = entry(1, "clock-in", time("2026-07-11", 8, 0)),
            clockOut = entry(2, "clock-out", time("2026-07-11", 17, 0))
        )
        assertEquals(9 * 60 * 60 * 1000L, session.effectiveDurationMillis(deductLunch = true))
    }

    // --- effectiveDurationMillis tests ---

    @Test
    fun effectiveDuration_deductDisabled_returnsRawDuration() {
        // 08:00 - 17:00 = 9h, deduct disabled → still 9h
        val session = TimeSession(
            clockIn = entry(1, "clock-in", time("2026-07-09", 8, 0)),
            clockOut = entry(2, "clock-out", time("2026-07-09", 17, 0))
        )
        assertEquals(9 * 60 * 60 * 1000L, session.effectiveDurationMillis(deductLunch = false))
    }

    @Test
    fun effectiveDuration_deductEnabled_subtractsLunch() {
        // 08:00 - 17:00 = 9h, deduct enabled → 9h - 45min = 8h15m
        val session = TimeSession(
            clockIn = entry(1, "clock-in", time("2026-07-09", 8, 0)),
            clockOut = entry(2, "clock-out", time("2026-07-09", 17, 0))
        )
        val expected = (8 * 60 + 15) * 60 * 1000L // 8h 15min
        assertEquals(expected, session.effectiveDurationMillis(deductLunch = true))
    }

    @Test
    fun effectiveDuration_deductEnabled_noOverlap() {
        // 08:00 - 11:00 = 3h, deduct enabled but no overlap → still 3h
        val session = TimeSession(
            clockIn = entry(1, "clock-in", time("2026-07-09", 8, 0)),
            clockOut = entry(2, "clock-out", time("2026-07-09", 11, 0))
        )
        assertEquals(3 * 60 * 60 * 1000L, session.effectiveDurationMillis(deductLunch = true))
    }

    @Test
    fun effectiveDuration_deductEnabled_partialOverlap() {
        // 11:00 - 12:30 = 1h30min, deduct 30min overlap → 1h
        val session = TimeSession(
            clockIn = entry(1, "clock-in", time("2026-07-09", 11, 0)),
            clockOut = entry(2, "clock-out", time("2026-07-09", 12, 30))
        )
        assertEquals(60 * 60 * 1000L, session.effectiveDurationMillis(deductLunch = true))
    }

    @Test
    fun effectiveDuration_neverNegative() {
        // Session entirely within lunch: 12:10 - 12:20 = 10min, deduct 10min → 0, not negative
        val session = TimeSession(
            clockIn = entry(1, "clock-in", time("2026-07-09", 12, 10)),
            clockOut = entry(2, "clock-out", time("2026-07-09", 12, 20))
        )
        assertEquals(0L, session.effectiveDurationMillis(deductLunch = true))
    }

    // --- SettingsViewModel persistence tests ---

    @Test
    fun deductLunchBreak_defaultIsFalse() {
        val settings = createTestSettings()
        val vm = SettingsViewModel(settings)
        assertFalse(vm.deductLunchBreak.value)
    }

    @Test
    fun deductLunchBreak_setPersists() {
        val settings = createTestSettings()
        val vm = SettingsViewModel(settings)
        vm.setDeductLunchBreak(true)
        assertTrue(vm.deductLunchBreak.value)
        assertEquals("true", settings.getString("deduct_lunch_break", ""))
    }

    @Test
    fun deductLunchBreak_loadsPersistedValue() {
        val settings = createTestSettings()
        settings.putString("deduct_lunch_break", "true")
        val vm = SettingsViewModel(settings)
        assertTrue(vm.deductLunchBreak.value)
    }

    @Test
    fun deductLunchBreak_toggleOffPersists() {
        val settings = createTestSettings()
        val vm = SettingsViewModel(settings)
        vm.setDeductLunchBreak(true)
        vm.setDeductLunchBreak(false)
        assertFalse(vm.deductLunchBreak.value)
        assertEquals("false", settings.getString("deduct_lunch_break", ""))
    }

    // --- Decimal formatting verification ---

    @Test
    fun testCase_844_to_1707_is_763() {
        // starting: 8:44; ending: 17:07
        // 8h 23m - 45m lunch = 7h 38m = 458m
        val session = TimeSession(
            clockIn = entry(1, "clock-in", time("2026-07-09", 8, 44)),
            clockOut = entry(2, "clock-out", time("2026-07-09", 17, 7))
        )
        val duration = session.effectiveDurationMillis(deductLunch = true)
        assertEquals("7.63", formatDuration(duration, DurationFormat.Decimal))
    }

    @Test
    fun testCase_840_to_1726_is_802() {
        // starting: 8:40; ending: 17:26
        // 8h 46m - 45m lunch = 8h 01m = 481m
        val session = TimeSession(
            clockIn = entry(1, "clock-in", time("2026-07-09", 8, 40)),
            clockOut = entry(2, "clock-out", time("2026-07-09", 17, 26))
        )
        val duration = session.effectiveDurationMillis(deductLunch = true)
        assertEquals("8.02", formatDuration(duration, DurationFormat.Decimal))
    }

    @Test
    fun testCase_847_to_1710_is_763() {
        // starting: 8:47; ending: 17:10
        // 8h 23m - 45m lunch = 7h 38m = 458m
        val session = TimeSession(
            clockIn = entry(1, "clock-in", time("2026-07-09", 8, 47)),
            clockOut = entry(2, "clock-out", time("2026-07-09", 17, 10))
        )
        val duration = session.effectiveDurationMillis(deductLunch = true)
        assertEquals("7.63", formatDuration(duration, DurationFormat.Decimal))
    }
}
