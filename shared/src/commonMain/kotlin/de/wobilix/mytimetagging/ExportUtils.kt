package de.wobilix.mytimetagging

import de.wobilix.mytimetagging.db.TimeEntry
import de.wobilix.mytimetagging.model.TimeEntryDto
import kotlinx.serialization.json.Json

enum class ExportFormat { JSON, CSV }

fun buildJsonExport(entries: List<TimeEntry>): String {
    val json = Json { prettyPrint = true }
    val dtos = entries.sortedBy { it.timestamp }.map { entry ->
        val action = entry.button_id.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        TimeEntryDto(action = action, timestamp = formatTimestampExport(entry.timestamp))
    }
    return json.encodeToString(dtos)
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
