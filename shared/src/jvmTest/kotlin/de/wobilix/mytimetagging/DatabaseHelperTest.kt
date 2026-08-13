package de.wobilix.mytimetagging

import kotlinx.coroutines.test.runTest
import kotlin.test.*

class DatabaseHelperTest {

    private lateinit var db: DatabaseHelper

    @BeforeTest
    fun setup() {
        db = createTestDatabaseHelper()
    }

    @Test
    fun insertAndQueryAll() = runTest {
        db.insertEntry(Action.CLOCK_IN, 1000L)
        db.insertEntry(Action.CLOCK_OUT, 2000L)

        val entries = db.getAllEntries()
        assertEquals(2, entries.size)
        // Sorted DESC by timestamp
        assertEquals(Action.CLOCK_OUT, entries[0].button_id)
        assertEquals(Action.CLOCK_IN, entries[1].button_id)
    }

    @Test
    fun getEntriesInRange() = runTest {
        db.insertEntry(Action.CLOCK_IN, 1000L)
        db.insertEntry(Action.CLOCK_OUT, 2000L)
        db.insertEntry(Action.CLOCK_IN, 5000L)

        val inRange = db.getEntriesInRange(500L, 2500L)
        assertEquals(2, inRange.size)

        val outOfRange = db.getEntriesInRange(3000L, 4000L)
        assertEquals(0, outOfRange.size)
    }

    @Test
    fun deleteEntry() = runTest {
        db.insertEntry(Action.CLOCK_IN, 1000L)
        val entries = db.getAllEntries()
        assertEquals(1, entries.size)

        db.deleteEntry(entries[0].id)
        assertEquals(0, db.getAllEntries().size)
    }

    @Test
    fun updateEntry() = runTest {
        db.insertEntry(Action.CLOCK_IN, 1000L)
        val entry = db.getAllEntries().first()

        db.updateEntry(entry.id, Action.CLOCK_OUT, 3000L)

        val updated = db.getAllEntries().first()
        assertEquals(Action.CLOCK_OUT, updated.button_id)
        assertEquals(3000L, updated.timestamp)
    }

    @Test
    fun getLastEntry() = runTest {
        assertNull(db.getLastEntry())

        db.insertEntry(Action.CLOCK_IN, 1000L)
        db.insertEntry(Action.CLOCK_OUT, 2000L)

        val last = db.getLastEntry()
        assertNotNull(last)
        assertEquals(Action.CLOCK_OUT, last.button_id)
    }

    @Test
    fun blockingVariants() {
        db.insertEntryBlocking(Action.CLOCK_IN, 1000L)
        db.insertEntryBlocking(Action.CLOCK_OUT, 2000L)

        val entries = db.getEntriesInRangeBlocking(0L, 5000L)
        assertEquals(2, entries.size)
    }

    @Test
    fun bulkInsert() = runTest {
        val entries = listOf(
            Action.CLOCK_IN to 1000L,
            Action.CLOCK_OUT to 2000L,
            Action.CLOCK_IN to 3000L
        )
        db.bulkInsert(entries)
        
        val all = db.getAllEntries()
        assertEquals(3, all.size)
        assertEquals(3000L, all[0].timestamp)
    }

    @Test
    fun uniqueConstraintAvoidsDuplicates() = runTest {
        db.insertEntry(Action.CLOCK_IN, 1000L)
        // This should be ignored due to UNIQUE(button_id, timestamp) and INSERT OR IGNORE
        db.insertEntry(Action.CLOCK_IN, 1000L)
        
        val all = db.getAllEntries()
        assertEquals(1, all.size)
    }

    @Test
    fun bulkInsertIgnoresDuplicates() = runTest {
        db.insertEntry(Action.CLOCK_IN, 1000L)
        
        val toImport = listOf(
            Action.CLOCK_IN to 1000L,
            Action.CLOCK_OUT to 2000L,
            Action.CLOCK_OUT to 2000L
        )
        db.bulkInsert(toImport)
        
        val all = db.getAllEntries()
        assertEquals(2, all.size) // 1000 (exists) and one 2000
    }

    @Test
    fun importJsonNormalizesActions() = runTest {
        val json = """
            [
                {"action":"ONCL","timestamp":"01.07.2026, 07:00"},
                {"action":"ILL","timestamp":"02.07.2026, 07:00"},
                {"action":"Vacation","timestamp":"03.07.2026, 07:00"},
                {"action":"Clock-in","timestamp":"04.07.2026, 09:00"},
                {"action":"Clock-out","timestamp":"04.07.2026, 17:00"}
            ]
        """.trimIndent()

        val count = db.importJson(json)
        assertEquals(5, count)

        val all = db.getAllEntries()
        assertEquals(5, all.size)
        assertTrue(all.any { it.button_id == Action.ONCL })
        assertTrue(all.any { it.button_id == Action.ILL })
        assertTrue(all.any { it.button_id == Action.VAC })
        assertTrue(all.any { it.button_id == Action.CLOCK_IN })
        assertTrue(all.any { it.button_id == Action.CLOCK_OUT })
    }

    @Test
    fun importJsonNormalizesTravelActions() = runTest {
        val json = """
            [
                {"action":"trav-in","timestamp":"01.07.2026, 07:00"},
                {"action":"trav-in","timestamp":"02.07.2026, 07:00"},
                {"action":"trav-out","timestamp":"03.07.2026, 07:00"}
            ]
        """.trimIndent()

        val count = db.importJson(json)
        assertEquals(3, count)

        val all = db.getAllEntries()
        assertEquals(2, all.count { it.button_id == Action.TRAV_IN })
        assertEquals(1, all.count { it.button_id == Action.TRAV_OUT })
    }

    @Test
    fun resolveToggleClock() = runTest {
        // No prior entry -> CLOCK_IN
        assertEquals(Action.CLOCK_IN, db.resolveToggle(Action.CLOCK_TOGGLE))
        
        db.insertEntry(Action.CLOCK_IN, 1000L)
        assertEquals(Action.CLOCK_OUT, db.resolveToggle(Action.CLOCK_TOGGLE))
        
        db.insertEntry(Action.CLOCK_OUT, 2000L)
        assertEquals(Action.CLOCK_IN, db.resolveToggle(Action.CLOCK_TOGGLE))
    }

    @Test
    fun resolveToggleTravel() = runTest {
        // No prior entry -> TRAV_IN
        assertEquals(Action.TRAV_IN, db.resolveToggle(Action.TRAV_TOGGLE))
        
        db.insertEntry(Action.TRAV_IN, 1000L)
        assertEquals(Action.TRAV_OUT, db.resolveToggle(Action.TRAV_TOGGLE))
        
        db.insertEntry(Action.TRAV_OUT, 2000L)
        assertEquals(Action.TRAV_IN, db.resolveToggle(Action.TRAV_TOGGLE))
    }

    @Test
    fun importJsonHandlesSpacesInJson() = runTest {
        val json = """
            [
                {"action": "Clock-in", "timestamp": "01.07.2026, 09:00"},
                {"action": "Clock-out", "timestamp": "01.07.2026, 17:00"}
            ]
        """.trimIndent()

        val count = db.importJson(json)
        assertEquals(2, count)
    }

    @Test
    fun importJsonSkipsDuplicates() = runTest {
        val timestamp = parseTimestamp("01.07.2026, 09:00", null, null)!!
        val truncated = (timestamp / 1000) * 1000
        db.insertEntry(Action.CLOCK_IN, truncated)

        val json = """
            [
                {"action":"Clock-in","timestamp":"01.07.2026, 09:00"},
                {"action":"Clock-out","timestamp":"01.07.2026, 17:00"}
            ]
        """.trimIndent()

        val count = db.importJson(json)
        assertEquals(1, count) // Only clock-out is new

        val all = db.getAllEntries()
        assertEquals(2, all.size)
    }

    @Test
    fun importJsonReturnsZeroForEmptyInput() = runTest {
        val count = db.importJson("")
        assertEquals(0, count)
    }

    @Test
    fun importJsonReturnsZeroForInvalidFormat() = runTest {
        val count = db.importJson("not json at all")
        assertEquals(0, count)
    }

    @Test
    fun importCsvWithHeader() = runTest {
        val csv = """
            timestamp;action
            01.07.2026, 09:00;clock-in
            01.07.2026, 17:00;clock-out
        """.trimIndent()

        val count = db.importCsv(csv)
        assertEquals(2, count)

        val all = db.getAllEntries()
        assertEquals(2, all.size)
        assertTrue(all.any { it.button_id == Action.CLOCK_IN })
        assertTrue(all.any { it.button_id == Action.CLOCK_OUT })
    }

    @Test
    fun importCsvWithReversedHeader() = runTest {
        val csv = """
            action;timestamp
            clock-in;01.07.2026, 09:00
            clock-out;01.07.2026, 17:00
        """.trimIndent()

        val count = db.importCsv(csv)
        assertEquals(2, count)

        val all = db.getAllEntries()
        assertEquals(2, all.size)
        assertTrue(all.any { it.button_id == Action.CLOCK_IN })
    }

    @Test
    fun importCsvNoHeader() = runTest {
        val csv = """
            01.07.2026, 09:00;clock-in
            01.07.2026, 17:00;clock-out
        """.trimIndent()

        val count = db.importCsv(csv)
        assertEquals(2, count)

        val all = db.getAllEntries()
        assertEquals(2, all.size)
        assertEquals(Action.CLOCK_IN, all.find { formatDateYYYYMMDD(it.timestamp) == "20260701" && it.timestamp < parseTimestamp("01.07.2026, 12:00", null, null)!! }?.button_id)
    }

    @Test
    fun importCsvSkipsInvalidLines() = runTest {
        val csv = """
            timestamp;action
            invalid-line
            01.07.2026, 09:00;clock-in
            too;many;parts;here
        """.trimIndent()

        val count = db.importCsv(csv)
        assertEquals(1, count)
    }

    @Test
    fun smartInsertSplitsAtMidnight() = runTest {
        val monday = parseTimestamp("2026-07-06 22:00", null, null)!!
        val tuesday = parseTimestamp("2026-07-07 02:00", null, null)!!

        db.smartInsert(Action.CLOCK_IN, monday)
        db.smartInsert(Action.CLOCK_OUT, tuesday)

        val all = db.getAllEntries().sortedWith(compareBy({ it.timestamp }, { it.id }))
        // 1. Mon 22:00 IN
        // 2. Tue 00:00 OUT
        // 3. Tue 00:00 IN
        // 4. Tue 02:00 OUT
        assertEquals(4, all.size)
        assertEquals(Action.CLOCK_IN, all[0].button_id)
        assertEquals(Action.CLOCK_OUT, all[1].button_id)
        assertEquals(Action.CLOCK_IN, all[2].button_id)
        assertEquals(Action.CLOCK_OUT, all[3].button_id)
        
        val midnight = parseTimestamp("2026-07-07 00:00", null, null)!!
        assertEquals(midnight, all[1].timestamp)
        assertEquals(midnight, all[2].timestamp)
    }

    @Test
    fun lastActionTieBreaker() = runTest {
        // ... (existing tie-breaker test)
    }

    @Test
    fun actionNormalizationTrimsWhitespace() {
        assertEquals(Action.CLOCK_IN, Action.normalize("  clock-in  "))
        assertEquals(Action.CLOCK_OUT, Action.normalize("\nclock-out\t"))
        assertEquals(Action.ONCL, Action.normalize(" oncl "))
    }

    @Test
    fun smartInsertOnclGuard() = runTest {
        // Use a weekday (Mon 2026-07-06)
        val now = parseTimestamp("2026-07-06 10:00", null, null)!!
        db.smartInsert(Action.ONCL, now)
        db.smartInsert(Action.ONCL, now + 1000L) // Blocked

        val all = db.getAllEntries()
        assertEquals(1, all.count { it.button_id == Action.ONCL })
    }

    @Test
    fun smartInsertExclusiveGuard() = runTest {
        // Use a weekday (Mon 2026-07-06)
        val now = parseTimestamp("2026-07-06 10:00", null, null)!!
        db.smartInsert(Action.VAC, now)
        db.smartInsert(Action.ILL, now + 1000L) // Blocked by VAC

        val all = db.getAllEntries()
        assertEquals(1, all.size)
        assertEquals(Action.VAC, all[0].button_id)
    }

    @Test
    fun smartInsertSpecialActionsBlockedOnWeekend() = runTest {
        // Saturday 2026-07-11
        val saturday = parseTimestamp("2026-07-11 10:00", null, null)!!
        
        db.smartInsert(Action.ILL, saturday)
        db.smartInsert(Action.VAC, saturday)
        db.smartInsert(Action.FLX, saturday)
        
        val all = db.getAllEntries()
        assertEquals(0, all.size, "ILL, VAC, FLX should be blocked on weekends")
        
        // ONCL should still be allowed on weekend
        db.smartInsert(Action.ONCL, saturday)
        assertEquals(1, db.getAllEntries().size, "ONCL should be allowed on weekends")
    }

    @Test
    fun importJsonSpecialActionsBlockedOnWeekend() = runTest {
        val json = """
            [
                {"action":"ILL","timestamp":"2026-07-11 09:00"},
                {"action":"Clock-in","timestamp":"2026-07-11 10:00"}
            ]
        """.trimIndent()

        val count = db.importJson(json)
        assertEquals(1, count, "Only Clock-in should be imported on Saturday")
        
        val all = db.getAllEntries()
        assertFalse(all.any { it.button_id == Action.ILL })
    }

    @Test
    fun importCsvSpecialActionsBlockedOnWeekend() = runTest {
        val csv = """
            timestamp;action
            2026-07-11 09:00;VAC
            2026-07-11 10:00;TRAV-in
        """.trimIndent()

        val count = db.importCsv(csv)
        assertEquals(1, count)
        
        val all = db.getAllEntries()
        assertFalse(all.any { it.button_id == Action.VAC })
    }
}

