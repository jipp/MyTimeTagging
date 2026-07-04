package de.wobilix.mytimetagging

import de.wobilix.mytimetagging.db.TimeEntry
import kotlin.test.Test
import kotlin.test.assertTrue

class ExportTest {

    @Test
    fun buildJsonExportFormat() {
        val timestamp = parseTimestamp("15.06.2026, 08:30", null, null)!!
        val entries = listOf(
            TimeEntry(1, Action.CHECK_IN, timestamp)
        )
        
        val json = buildJsonExport(entries)
        
        // Expected format:
        // [
        //     {"action":"Check-in","timestamp":"15.06.2026, 08:30"}
        // ]
        assertTrue(json.contains("\"action\":\"Check-in\""))
        assertTrue(json.contains("\"timestamp\":\"15.06.2026, 08:30\""))
        assertTrue(json.startsWith("[\n    {"))
        assertTrue(json.endsWith("}\n]"))
    }

    @Test
    fun buildJsonExportSorting() {
        val ts1 = parseTimestamp("15.06.2026, 08:00", null, null)!!
        val ts2 = parseTimestamp("15.06.2026, 17:00", null, null)!!
        val entries = listOf(
            TimeEntry(2, Action.CHECK_OUT, ts2),
            TimeEntry(1, Action.CHECK_IN, ts1)
        )
        
        val json = buildJsonExport(entries)
        
        val checkInIndex = json.indexOf("Check-in")
        val checkOutIndex = json.indexOf("Check-out")
        
        assertTrue(checkInIndex < checkOutIndex, "Check-in should come before Check-out when sorted by timestamp")
    }

    @Test
    fun buildJsonExportActionCapitalization() {
        val timestamp = 0L
        val entries = listOf(
            TimeEntry(1, "check-in", timestamp),
            TimeEntry(2, "ONCL", timestamp),
            TimeEntry(3, "ill", timestamp)
        )
        
        val json = buildJsonExport(entries)
        
        assertTrue(json.contains("\"action\":\"Check-in\""))
        assertTrue(json.contains("\"action\":\"ONCL\""))
        assertTrue(json.contains("\"action\":\"Ill\""))
    }
}
