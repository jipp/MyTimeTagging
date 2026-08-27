package de.wobilix.mytimetagging

import de.wobilix.mytimetagging.db.TimeEntry
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.test.assertEquals

class ExportTest {

    @Test
    fun buildJsonExportFormat() {
        val timestamp = parseTimestamp("15.06.2026, 08:30", null, null)!!
        val entries = listOf(
            TimeEntry(1, Action.CLOCK_IN, timestamp)
        )
        
        val json = buildJsonExport(entries)
        
        // Expected format:
        // [
        //     {"timestamp":"15.06.2026, 08:30","action":"Clock-in"}
        // ]
        assertTrue(json.contains("\"action\""))
        assertTrue(json.contains("\"Clock-in\""))
        assertTrue(json.contains("\"timestamp\""))
        assertTrue(json.contains("\"15.06.2026, 08:30\""))
        assertTrue(json.trim().startsWith("["), "Should start with [")
        assertTrue(json.contains("{"), "Should contain {")
        assertTrue(json.trim().endsWith("]"), "Should end with ]")
        // Verify timestamp comes before action
        val tsIdx = json.indexOf("\"timestamp\"")
        val actIdx = json.indexOf("\"action\"")
        assertTrue(tsIdx < actIdx, "timestamp should come before action in JSON")
    }

    @Test
    fun buildJsonExportSorting() {
        val ts1 = parseTimestamp("15.06.2026, 08:00", null, null)!!
        val ts2 = parseTimestamp("15.06.2026, 17:00", null, null)!!
        val entries = listOf(
            TimeEntry(2, Action.CLOCK_OUT, ts2),
            TimeEntry(1, Action.CLOCK_IN, ts1)
        )
        
        val json = buildJsonExport(entries)
        
        val clockInIndex = json.indexOf("Clock-in")
        val clockOutIndex = json.indexOf("Clock-out")
        
        assertTrue(clockInIndex < clockOutIndex, "Clock-in should come before Clock-out when sorted by timestamp")
    }

    @Test
    fun buildJsonExportActionCapitalization() {
        val timestamp = 0L
        val entries = listOf(
            TimeEntry(1, "clock-in", timestamp),
            TimeEntry(2, "ONCL", timestamp),
            TimeEntry(3, "ill", timestamp),
            TimeEntry(4, Action.TRAV_IN, timestamp),
            TimeEntry(5, Action.TRAV_OUT, timestamp)
        )
        
        val json = buildJsonExport(entries)
        
        assertTrue(json.contains("\"Clock-in\""))
        assertTrue(json.contains("\"ONCL\""))
        assertTrue(json.contains("\"Ill\""))
        assertTrue(json.contains("\"TRAV-in\""))
        assertTrue(json.contains("\"TRAV-out\""))
    }

    @Test
    fun buildCsvExportFormat() {
        val timestamp = parseTimestamp("15.06.2026, 08:30", null, null)!!
        val entries = listOf(
            TimeEntry(1, Action.CLOCK_IN, timestamp)
        )

        val csv = buildCsvExport(entries)

        val lines = csv.lines()
        assertEquals("timestamp;action", lines[0])
        assertEquals("15.06.2026, 08:30;Clock-in", lines[1])
    }

    @Test
    fun buildCsvExportSorting() {
        val ts1 = parseTimestamp("15.06.2026, 08:00", null, null)!!
        val ts2 = parseTimestamp("15.06.2026, 17:00", null, null)!!
        val entries = listOf(
            TimeEntry(2, Action.CLOCK_OUT, ts2),
            TimeEntry(1, Action.CLOCK_IN, ts1)
        )

        val csv = buildCsvExport(entries)
        val lines = csv.lines()

        assertTrue(lines[1].endsWith(";Clock-in"), "First data row should be Clock-in")
        assertTrue(lines[2].endsWith(";Clock-out"), "Second data row should be Clock-out")
    }

    @Test
    fun buildCsvExportActionCapitalization() {
        val timestamp = 0L
        val entries = listOf(
            TimeEntry(1, "clock-in", timestamp),
            TimeEntry(2, "ONCL", timestamp),
            TimeEntry(3, "ill", timestamp),
            TimeEntry(4, Action.TRAV_IN, timestamp),
            TimeEntry(5, Action.TRAV_OUT, timestamp)
        )

        val csv = buildCsvExport(entries)

        assertTrue(csv.contains("Clock-in"))
        assertTrue(csv.contains("ONCL"))
        assertTrue(csv.contains("Ill"))
        assertTrue(csv.contains("TRAV-in"))
        assertTrue(csv.contains("TRAV-out"))
    }

    @Test
    fun buildExportDispatchesCorrectly() {
        val timestamp = parseTimestamp("15.06.2026, 08:30", null, null)!!
        val entries = listOf(
            TimeEntry(1, Action.CLOCK_IN, timestamp)
        )

        val json = buildExport(entries, ExportFormat.JSON)
        val csv = buildExport(entries, ExportFormat.CSV)

        assertTrue(json.startsWith("["))
        assertTrue(csv.startsWith("timestamp;action"))
    }

    @Test
    fun exportFileExtensionReturnsCorrectValues() {
        assertEquals("json", exportFileExtension(ExportFormat.JSON))
        assertEquals("csv", exportFileExtension(ExportFormat.CSV))
    }
}
