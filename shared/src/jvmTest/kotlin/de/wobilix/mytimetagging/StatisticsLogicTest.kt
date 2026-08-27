package de.wobilix.mytimetagging

import de.wobilix.mytimetagging.db.TimeEntry
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class StatisticsLogicTest {

    @Test
    fun computeMonthlyStatsEmpty() {
        val stats = computeMonthlyStats(emptyList(), emptyList(), false)
        assertTrue(stats.isEmpty())
    }

    @Test
    fun computeMonthlyStatsBasic() {
        // 2026-06-15 08:00 to 17:00 (9 hours = 32,400,000 ms)
        val t1 = parseTimestamp("2026-06-15 08:00", null, null)!!
        val t2 = parseTimestamp("2026-06-15 17:00", null, null)!!
        
        val entries = listOf(
            TimeEntry(1, Action.CLOCK_IN, t1),
            TimeEntry(2, Action.CLOCK_OUT, t2)
        )
        val sessions = listOf(TimeSession(TimeEntry(1, Action.CLOCK_IN, t1), TimeEntry(2, Action.CLOCK_OUT, t2)))
        
        val stats = computeMonthlyStats(entries, sessions, false)
        
        assertEquals(1, stats.size)
        val june = stats[0]
        assertEquals(2026, june.year)
        assertEquals(6, june.month)
        assertEquals(32_400_000L, june.totalMillis)
        assertEquals(1, june.workDays)
    }

    @Test
    fun computeMonthlyStatsWorkDaysCount() {
        // Two sessions on same day should count as 1 work day
        val t1 = parseTimestamp("2026-06-15 08:00", null, null)!!
        val t2 = parseTimestamp("2026-06-15 12:00", null, null)!!
        val t3 = parseTimestamp("2026-06-15 13:00", null, null)!!
        val t4 = parseTimestamp("2026-06-15 17:00", null, null)!!
        
        val entries = listOf(
            TimeEntry(1, Action.CLOCK_IN, t1),
            TimeEntry(2, Action.CLOCK_OUT, t2),
            TimeEntry(3, Action.CLOCK_IN, t3),
            TimeEntry(4, Action.CLOCK_OUT, t4)
        )
        val sessions = listOf(
            TimeSession(TimeEntry(1, Action.CLOCK_IN, t1), TimeEntry(2, Action.CLOCK_OUT, t2)),
            TimeSession(TimeEntry(3, Action.CLOCK_IN, t3), TimeEntry(4, Action.CLOCK_OUT, t4))
        )
        
        val stats = computeMonthlyStats(entries, sessions, false)
        assertEquals(1, stats[0].workDays)
    }

    @Test
    fun computeMonthlyStatsSpecialActions() {
        val t1 = parseTimestamp("2026-06-15 09:00", null, null)!!
        val t2 = parseTimestamp("2026-06-16 09:00", null, null)!!
        val t3 = parseTimestamp("2026-06-17 09:00", null, null)!!
        val t4 = parseTimestamp("2026-06-18 09:00", null, null)!!
        
        val entries = listOf(
            TimeEntry(1, Action.ONCL, t1),
            TimeEntry(2, Action.ILL, t2),
            TimeEntry(3, Action.VAC, t3),
            TimeEntry(4, Action.FLX, t4)
        )
        
        val stats = computeMonthlyStats(entries, emptyList(), false)
        
        assertEquals(1, stats.size)
        val june = stats[0]
        assertEquals(1.0, june.onclCount)
        assertEquals(1.0, june.illCount)
        assertEquals(1.0, june.vacCount)
        assertEquals(1.0, june.flxCount)
        assertEquals(0, june.workDays)
    }

    @Test
    fun computeMonthlyStatsTravelTime() {
        val t1 = parseTimestamp("2026-06-15 08:00", null, null)!!
        val t2 = parseTimestamp("2026-06-15 10:00", null, null)!! // 2h travel
        
        val entries = listOf(
            TimeEntry(1, Action.TRAV_IN, t1),
            TimeEntry(2, Action.TRAV_OUT, t2)
        )
        val sessions = listOf(
            TimeSession(TimeEntry(1, Action.TRAV_IN, t1), TimeEntry(2, Action.TRAV_OUT, t2))
        )
        
        val stats = computeMonthlyStats(entries, sessions, false)
        
        assertEquals(7_200_000L, stats[0].travMillis)
    }

    @Test
    fun computeMonthlyStatsSorting() {
        val tJune = parseTimestamp("2026-06-15 09:00", null, null)!!
        val tMay = parseTimestamp("2026-05-15 09:00", null, null)!!
        
        val entries = listOf(
            TimeEntry(1, Action.VAC, tMay),
            TimeEntry(2, Action.VAC, tJune)
        )
        
        val stats = computeMonthlyStats(entries, emptyList(), false)
        
        assertEquals(2, stats.size)
        assertEquals(6, stats[0].month) // June first
        assertEquals(5, stats[1].month) // Then May
    }

    @Test
    fun formatMonthYearTest() {
        assertEquals("06/2026", formatMonthYear(6, 2026))
        assertEquals("01/2026", formatMonthYear(1, 2026))
        assertEquals("12/2026", formatMonthYear(12, 2026))
    }

    @Test
    fun computeMonthlyStatsHalfDayDates() {
        val t1 = parseTimestamp("2026-12-24 09:00", null, null)!! // Christmas Eve
        val t2 = parseTimestamp("2026-12-25 09:00", null, null)!! // Christmas
        
        val entries = listOf(
            TimeEntry(1, Action.VAC, t1),
            TimeEntry(2, Action.VAC, t2)
        )
        
        // 12-24 is half-day
        val stats = computeMonthlyStats(entries, emptyList(), false, "12-24")
        
        assertEquals(1, stats.size)
        assertEquals(1.5, stats[0].vacCount, "12-24 (0.5) + 12-25 (1.0) = 1.5")
    }

    @Test
    fun computeMonthlyStatsMultipleHalfDayDates() {
        val t1 = parseTimestamp("2026-12-24 09:00", null, null)!!
        val t2 = parseTimestamp("2026-12-31 09:00", null, null)!!
        
        val entries = listOf(
            TimeEntry(1, Action.FLX, t1),
            TimeEntry(2, Action.FLX, t2)
        )
        
        val stats = computeMonthlyStats(entries, emptyList(), false, "12-24, 12-31")
        
        assertEquals(1, stats.size)
        assertEquals(1.0, stats[0].flxCount, "Two half-days = 1.0")
    }
}
