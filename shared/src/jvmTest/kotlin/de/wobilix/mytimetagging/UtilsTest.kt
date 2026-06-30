package de.wobilix.mytimetagging

import kotlin.test.*

class UtilsTest {

    @Test
    fun formatDurationZero() {
        assertEquals("00:00:00", formatDuration(0L))
    }

    @Test
    fun formatDurationSeconds() {
        assertEquals("00:00:45", formatDuration(45_000L))
    }

    @Test
    fun formatDurationMinutes() {
        assertEquals("00:05:30", formatDuration(330_000L))
    }

    @Test
    fun formatDurationHours() {
        assertEquals("02:30:00", formatDuration(9_000_000L))
    }

    @Test
    fun formatDurationLargeValue() {
        // 10 hours 15 minutes 30 seconds
        val millis = (10 * 3600 + 15 * 60 + 30) * 1000L
        assertEquals("10:15:30", formatDuration(millis))
    }

    @Test
    fun actionConstants() {
        assertEquals("check-in", Action.CHECK_IN)
        assertEquals("check-out", Action.CHECK_OUT)
        assertEquals("oncl", Action.ONCL)
    }

    @Test
    fun actionAll() {
        assertEquals(setOf("check-in", "check-out", "oncl"), Action.all)
        assertTrue(Action.CHECK_IN in Action.all)
        assertTrue(Action.CHECK_OUT in Action.all)
        assertTrue(Action.ONCL in Action.all)
        assertFalse("invalid" in Action.all)
    }

    @Test
    fun formatDateRoundTrip() {
        val millis = parseDateToMillis("2026-06-15")
        assertNotNull(millis)
        assertEquals("2026-06-15", formatDate(millis))
    }

    @Test
    fun parseDateToMillisInvalid() {
        assertNull(parseDateToMillis("not-a-date"))
        assertNull(parseDateToMillis(""))
        assertNull(parseDateToMillis("2026/06/15"))
    }

    @Test
    fun formatTimestampRoundTrip() {
        val millis = parseTimestamp("2026-06-15 14:30:00")
        assertNotNull(millis)
        assertEquals("2026-06-15 14:30:00", formatTimestamp(millis))
    }

    @Test
    fun parseTimestampInvalid() {
        assertNull(parseTimestamp("not-a-timestamp"))
        assertNull(parseTimestamp(""))
    }

    @Test
    fun isWeekdayMonday() {
        // 2026-06-15 is a Monday
        val monday = parseDateToMillis("2026-06-15")!!
        assertTrue(isWeekday(monday))
    }

    @Test
    fun isWeekdaySaturday() {
        // 2026-06-13 is a Saturday
        val saturday = parseDateToMillis("2026-06-13")!!
        assertFalse(isWeekday(saturday))
    }

    @Test
    fun isWeekdaySunday() {
        // 2026-06-14 is a Sunday
        val sunday = parseDateToMillis("2026-06-14")!!
        assertFalse(isWeekday(sunday))
    }
}
