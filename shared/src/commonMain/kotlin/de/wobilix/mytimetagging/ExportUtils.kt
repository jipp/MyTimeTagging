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

/** Resolves a persisted export-format string, falling back to JSON for unknown values. */
fun resolveExportFormat(formatStr: String): ExportFormat =
    try { ExportFormat.valueOf(formatStr) } catch (_: IllegalArgumentException) { ExportFormat.JSON }

/**
 * Builds the canonical export file name spanning the earliest to latest entry,
 * e.g. "mytimetagging_20260101_20260131.json". [entries] must be non-empty.
 */
fun exportFileName(entries: List<TimeEntry>, format: ExportFormat): String {
    val startDate = formatDateYYYYMMDD(entries.minOf { it.timestamp })
    val endDate = formatDateYYYYMMDD(entries.maxOf { it.timestamp })
    return "mytimetagging_${startDate}_$endDate.${exportFileExtension(format)}"
}

/**
 * Serializes [entries] and writes them to the configured export folder. The file name spans
 * the earliest to latest entry timestamp.
 *
 * Returns the saved file path, or `null` if there are no entries to export or the write failed.
 * This centralizes format resolution, file naming, and persistence so the UI, intent, and CLI
 * entry points stay consistent.
 */
fun exportEntriesToFolder(
    entries: List<TimeEntry>,
    formatStr: String,
    folderPath: String,
): String? {
    if (entries.isEmpty()) return null
    val format = resolveExportFormat(formatStr)
    val content = buildExport(entries, format)
    val fileName = exportFileName(entries, format)
    return saveFileToExportFolder(fileName, content, folderPath)
}
