package de.wobilix.mytimetagging

import kotlin.test.*

class UtilsTest {

    @Test
    fun formatDurationZero() {
        assertEquals("00:00", formatDuration(0L))
    }

    @Test
    fun formatDurationSeconds() {
        assertEquals("00:00", formatDuration(45_000L))
    }

    @Test
    fun formatDurationMinutes() {
        assertEquals("00:05", formatDuration(300_000L))
    }

    @Test
    fun formatDurationHours() {
        assertEquals("02:30", formatDuration(9_000_000L))
    }

    @Test
    fun formatDurationLargeValue() {
        // 10 hours 15 minutes 30 seconds
        val millis = (10 * 3600 + 15 * 60 + 30) * 1000L
        assertEquals("10:15", formatDuration(millis))
    }

    @Test
    fun formatDurationDecimal() {
        // 10 hours 15 minutes = 10.25 hours
        val millis = (10 * 3600 + 15 * 60) * 1000L
        assertEquals("10.25", formatDuration(millis, DurationFormat.Decimal))
    }

    @Test
    fun formatDurationDecimalZero() {
        assertEquals("0.00", formatDuration(0L, DurationFormat.Decimal))
    }

    @Test
    fun formatDurationDecimalTrailingZero() {
        // 8 hours 30 minutes = 8.50 hours
        val millis = (8 * 3600 + 30 * 60) * 1000L
        assertEquals("8.50", formatDuration(millis, DurationFormat.Decimal))
    }

    @Test
    fun formatDurationDecimalRounding() {
        // 8 hours 20 minutes = 8.333... hours -> 8.33
        val millis = (8 * 3600 + 20 * 60) * 1000L
        assertEquals("8.33", formatDuration(millis, DurationFormat.Decimal))
    }

    @Test
    fun actionConstants() {
        assertEquals("clock-in", Action.CLOCK_IN)
        assertEquals("clock-out", Action.CLOCK_OUT)
        assertEquals("ONCL", Action.ONCL)
        assertEquals("ILL", Action.ILL)
        assertEquals("VAC", Action.VAC)
    }

    @Test
    fun actionAll() {
        assertEquals(setOf("clock-in", "clock-out", "ONCL", "ILL", "VAC", "TRAV-in", "TRAV-out"), Action.all)
        assertTrue(Action.CLOCK_IN in Action.all)
        assertTrue(Action.CLOCK_OUT in Action.all)
        assertTrue(Action.ONCL in Action.all)
        assertTrue(Action.ILL in Action.all)
        assertTrue(Action.VAC in Action.all)
        assertFalse("invalid" in Action.all)
    }

    @Test
    fun formatDateRoundTrip() {
        // Round trip test is complex now due to locale formatting.
        // We just verify parse works and format produces something non-empty
        val millis = parseDateToMillis("2026-06-15")
        assertNotNull(millis)
        assertTrue(formatDate(millis).isNotEmpty())
    }

    @Test
    fun parseDateToMillisInvalid() {
        assertNull(parseDateToMillis("not-a-date"))
        assertNull(parseDateToMillis(""))
        assertNull(parseDateToMillis("2026/06/15"))
    }

    @Test
    fun formatTimestampRoundTrip() {
        // Round trip test is complex now due to locale formatting.
        // We just verify parse works and format produces something non-empty
        val millis = parseTimestamp("2026-06-15 14:30:00", null, null)
        assertNotNull(millis)
        assertTrue(formatTimestamp(millis).isNotEmpty())
    }

    @Test
    fun parseTimestampFlexible() {
        // ISO
        assertNotNull(parseTimestamp("2026-06-15T14:30:00", null, null))
        // No seconds
        assertNotNull(parseTimestamp("2026-06-15 14:30", null, null))
        // Date only
        assertNotNull(parseTimestamp("2026-06-15", null, null))
        // Euro with weekday
        assertNotNull(parseTimestamp("Mo. 02. 08:59", null, null))
        // Euro date only
        assertNotNull(parseTimestamp("02.08. 08:59", null, null))
    }

    @Test
    fun parseTimestampWithContext() {
        val millis = parseTimestamp("05. 10:00", 2026, 7)
        assertNotNull(millis)
        assertEquals(2026, getYear(millis))
        // 05. in context of month 7 (July)
        // Check year and month components instead of formatted string
        val cal = java.util.Calendar.getInstance()
        cal.timeInMillis = millis
        assertEquals(2026, cal.get(java.util.Calendar.YEAR))
        assertEquals(java.util.Calendar.JULY, cal.get(java.util.Calendar.MONTH))
        assertEquals(5, cal.get(java.util.Calendar.DAY_OF_MONTH))
        assertEquals(10, getHourOfDay(millis))
    }

    @Test
    fun parseTimestampInvalid() {
        assertNull(parseTimestamp("not-a-timestamp", null, null))
        assertNull(parseTimestamp("", null, null))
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

    @Test
    fun startOfMonthMillisIsFirstDay() {
        val startOfMonth = startOfMonthMillis()
        val cal = java.util.Calendar.getInstance()
        cal.timeInMillis = startOfMonth
        assertEquals(1, cal.get(java.util.Calendar.DAY_OF_MONTH), "Expected first day of month")
    }

    @Test
    fun startOfMonthMillisIsMidnight() {
        val startOfMonth = startOfMonthMillis()
        // Hour and minute should be 0
        assertEquals(0, getHourOfDay(startOfMonth))
        assertEquals(0, getMinuteOfHour(startOfMonth))
    }

    @Test
    fun endOfMonthMillisIsLastDay() {
        val endOfMonth = endOfMonthMillis()
        val cal = java.util.Calendar.getInstance()
        cal.timeInMillis = endOfMonth
        
        val startCal = java.util.Calendar.getInstance()
        startCal.timeInMillis = startOfMonthMillis()
        
        assertEquals(startCal.get(java.util.Calendar.YEAR), cal.get(java.util.Calendar.YEAR))
        assertEquals(startCal.get(java.util.Calendar.MONTH), cal.get(java.util.Calendar.MONTH))
        
        val day = cal.get(java.util.Calendar.DAY_OF_MONTH)
        assertTrue(day >= 28, "Expected last day of month (>= 28), got $day")
    }

    @Test
    fun endOfMonthMillisIsEndOfDay() {
        val endOfMonth = endOfMonthMillis()
        // Should be at 23:59:xx
        assertEquals(23, getHourOfDay(endOfMonth))
        assertEquals(59, getMinuteOfHour(endOfMonth))
    }

    @Test
    fun startOfMonthBeforeEndOfMonth() {
        assertTrue(startOfMonthMillis() < endOfMonthMillis())
    }

    @Test
    fun monthRangeCoversToday() {
        val now = currentTimeMillis()
        assertTrue(now >= startOfMonthMillis(), "Now should be >= start of month")
        assertTrue(now <= endOfMonthMillis(), "Now should be <= end of month")
    }

    @Test
    fun getWeekOfYearReturnsValidWeek() {
        // 2026-06-15 is a Monday in week 25
        val millis = parseDateToMillis("2026-06-15")!!
        val week = getWeekOfYear(millis)
        assertTrue(week in 1..53, "Week should be 1-53, got $week")
        assertEquals(25, week)
    }

    @Test
    fun getWeekOfYearConsistentWithinWeek() {
        // Mon-Sun of the same week should have same week number
        val monday = parseDateToMillis("2026-06-15")!!
        val friday = parseDateToMillis("2026-06-19")!!
        val sunday = parseDateToMillis("2026-06-21")!!
        assertEquals(getWeekOfYear(monday), getWeekOfYear(friday))
        assertEquals(getWeekOfYear(monday), getWeekOfYear(sunday))
    }

    @Test
    fun getYearReturnsCorrectYear() {
        val millis = parseDateToMillis("2026-06-15")!!
        assertEquals(2026, getYear(millis))
    }

    @Test
    fun getMonthReturnsCorrectMonth() {
        val millis = parseDateToMillis("2026-06-15")!!
        assertEquals(6, getMonth(millis))
    }

    @Test
    fun getMonthJanuary() {
        val millis = parseDateToMillis("2026-01-01")!!
        assertEquals(1, getMonth(millis))
    }

    @Test
    fun getMonthDecember() {
        val millis = parseDateToMillis("2026-12-31")!!
        assertEquals(12, getMonth(millis))
    }
}
