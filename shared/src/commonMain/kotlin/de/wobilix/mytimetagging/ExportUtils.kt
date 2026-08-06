package de.wobilix.mytimetagging

import de.wobilix.mytimetagging.db.TimeEntry

enum class ExportFormat { JSON, CSV }

fun buildJsonExport(entries: List<TimeEntry>): String {
    val items = entries.sortedBy { it.timestamp }.joinToString(",\n    ") { entry ->
        val action = entry.button_id.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        """{"timestamp":"${formatTimestampExport(entry.timestamp)}","action":"$action"}"""
    }
    return "[\n    $items\n]"
}

fun buildCsvExport(entries: List<TimeEntry>): String {
    val header = "timestamp;action"
    val rows = entries.sortedBy { it.timestamp }.joinToString("\n") { entry ->
        val action = entry.button_id.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        "${formatTimestampExport(entry.timestamp)};$action"
    }
    return "$header\n$rows"
}

fun buildExport(entries: List<TimeEntry>, format: ExportFormat): String {
    return when (format) {
        ExportFormat.JSON -> buildJsonExport(entries)
        ExportFormat.CSV -> buildCsvExport(entries)
    }
}

fun exportFileExtension(format: ExportFormat): String {
    return when (format) {
        ExportFormat.JSON -> "json"
        ExportFormat.CSV -> "csv"
    }
}
