package de.wobilix.mytimetagging

import de.wobilix.mytimetagging.db.TimeEntry

fun buildJsonExport(entries: List<TimeEntry>): String {
    val items = entries.sortedBy { it.timestamp }.joinToString(",\n    ") { entry ->
        """{"action":"${entry.button_id}","timestamp":"${formatTimestamp(entry.timestamp)}"}"""
    }
    return "[\n    $items\n]"
}
