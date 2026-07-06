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
        db.insertEntry(Action.CHECK_IN, 1000L)
        db.insertEntry(Action.CHECK_OUT, 2000L)

        val entries = db.getAllEntries()
        assertEquals(2, entries.size)
        // Sorted DESC by timestamp
        assertEquals(Action.CHECK_OUT, entries[0].button_id)
        assertEquals(Action.CHECK_IN, entries[1].button_id)
    }

    @Test
    fun getEntriesInRange() = runTest {
        db.insertEntry(Action.CHECK_IN, 1000L)
        db.insertEntry(Action.CHECK_OUT, 2000L)
        db.insertEntry(Action.CHECK_IN, 5000L)

        val inRange = db.getEntriesInRange(500L, 2500L)
        assertEquals(2, inRange.size)

        val outOfRange = db.getEntriesInRange(3000L, 4000L)
        assertEquals(0, outOfRange.size)
    }

    @Test
    fun deleteEntry() = runTest {
        db.insertEntry(Action.CHECK_IN, 1000L)
        val entries = db.getAllEntries()
        assertEquals(1, entries.size)

        db.deleteEntry(entries[0].id)
        assertEquals(0, db.getAllEntries().size)
    }

    @Test
    fun updateEntry() = runTest {
        db.insertEntry(Action.CHECK_IN, 1000L)
        val entry = db.getAllEntries().first()

        db.updateEntry(entry.id, Action.CHECK_OUT, 3000L)

        val updated = db.getAllEntries().first()
        assertEquals(Action.CHECK_OUT, updated.button_id)
        assertEquals(3000L, updated.timestamp)
    }

    @Test
    fun getLastEntry() = runTest {
        assertNull(db.getLastEntry())

        db.insertEntry(Action.CHECK_IN, 1000L)
        db.insertEntry(Action.CHECK_OUT, 2000L)

        val last = db.getLastEntry()
        assertNotNull(last)
        assertEquals(Action.CHECK_OUT, last.button_id)
    }

    @Test
    fun blockingVariants() {
        db.insertEntryBlocking(Action.CHECK_IN, 1000L)
        db.insertEntryBlocking(Action.CHECK_OUT, 2000L)

        val entries = db.getEntriesInRangeBlocking(0L, 5000L)
        assertEquals(2, entries.size)
    }

    @Test
    fun bulkInsert() = runTest {
        val entries = listOf(
            Action.CHECK_IN to 1000L,
            Action.CHECK_OUT to 2000L,
            Action.CHECK_IN to 3000L
        )
        db.bulkInsert(entries)
        
        val all = db.getAllEntries()
        assertEquals(3, all.size)
        assertEquals(3000L, all[0].timestamp)
    }

    @Test
    fun uniqueConstraintAvoidsDuplicates() = runTest {
        db.insertEntry(Action.CHECK_IN, 1000L)
        // This should be ignored due to UNIQUE(button_id, timestamp) and INSERT OR IGNORE
        db.insertEntry(Action.CHECK_IN, 1000L)
        
        val all = db.getAllEntries()
        assertEquals(1, all.size)
    }

    @Test
    fun bulkInsertIgnoresDuplicates() = runTest {
        db.insertEntry(Action.CHECK_IN, 1000L)
        
        val toImport = listOf(
            Action.CHECK_IN to 1000L,
            Action.CHECK_OUT to 2000L,
            Action.CHECK_OUT to 2000L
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
                {"action":"Check-in","timestamp":"04.07.2026, 09:00"},
                {"action":"Check-out","timestamp":"04.07.2026, 17:00"}
            ]
        """.trimIndent()

        val count = db.importJson(json)
        assertEquals(5, count)

        val all = db.getAllEntries()
        assertEquals(5, all.size)
        assertTrue(all.any { it.button_id == Action.ONCL })
        assertTrue(all.any { it.button_id == Action.ILL })
        assertTrue(all.any { it.button_id == Action.VAC })
        assertTrue(all.any { it.button_id == Action.CHECK_IN })
        assertTrue(all.any { it.button_id == Action.CHECK_OUT })
    }

    @Test
    fun importJsonNormalizesTravelActions() = runTest {
        val json = """
            [
                {"action":"travel","timestamp":"01.07.2026, 07:00"},
                {"action":"trav-in","timestamp":"02.07.2026, 07:00"},
                {"action":"trav-out","timestamp":"03.07.2026, 07:00"}
            ]
        """.trimIndent()

        val count = db.importJson(json)
        assertEquals(3, count)

        val all = db.getAllEntries()
        // "travel" maps to TRAV_IN in DatabaseHelper.normalizeAction
        assertEquals(2, all.count { it.button_id == Action.TRAV_IN })
        assertEquals(1, all.count { it.button_id == Action.TRAV_OUT })
    }

    @Test
    fun importJsonHandlesSpacesInJson() = runTest {
        val json = """
            [
                {"action": "Check-in", "timestamp": "01.07.2026, 09:00"},
                {"action": "Check-out", "timestamp": "01.07.2026, 17:00"}
            ]
        """.trimIndent()

        val count = db.importJson(json)
        assertEquals(2, count)
    }

    @Test
    fun importJsonSkipsDuplicates() = runTest {
        val timestamp = parseTimestamp("01.07.2026, 09:00", null, null)!!
        val truncated = (timestamp / 1000) * 1000
        db.insertEntry(Action.CHECK_IN, truncated)

        val json = """
            [
                {"action":"Check-in","timestamp":"01.07.2026, 09:00"},
                {"action":"Check-out","timestamp":"01.07.2026, 17:00"}
            ]
        """.trimIndent()

        val count = db.importJson(json)
        assertEquals(1, count) // Only check-out is new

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
}
