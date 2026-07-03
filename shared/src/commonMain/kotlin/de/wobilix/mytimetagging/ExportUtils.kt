package de.wobilix.mytimetagging

import de.wobilix.mytimetagging.db.TimeEntry

fun buildJsonExport(entries: List<TimeEntry>): String {
    val items = entries.sortedBy { it.timestamp }.joinToString(",\n    ") { entry ->
        val action = entry.button_id.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        """{"action":"$action","timestamp":"${formatTimestampExport(entry.timestamp)}"}"""
    }
    return "[\n    $items\n]"
}
