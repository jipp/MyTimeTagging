package de.wobilix.mytimetagging

expect fun currentTimeMillis(): Long

expect fun startOfTodayMillis(): Long

expect fun formatTimestamp(millis: Long): String

expect fun formatTimestampISO(millis: Long): String

expect fun formatTimestampExport(millis: Long): String

expect fun formatTime(millis: Long): String

expect fun formatDate(millis: Long): String

expect fun formatDateYYYYMMDD(millis: Long): String

expect fun formatDateWithWeekday(millis: Long): String

expect fun parseDateToMillis(formatted: String): Long?

expect fun parseTimestamp(formatted: String, contextYear: Int?, contextMonth: Int?): Long?

expect fun saveFileToExportFolder(fileName: String, content: String, folderPath: String?): String?

data class FileData(val name: String, val content: String)
expect suspend fun pickFileAndReadContent(): FileData?

expect suspend fun pickFolder(): String?

expect fun isWeekday(millis: Long): Boolean

expect fun getHourOfDay(millis: Long): Int

expect fun getMinuteOfHour(millis: Long): Int

expect fun combineDateAndTime(dateMillis: Long, hour: Int, minute: Int): Long

expect fun startOfMonthMillis(): Long

expect fun endOfMonthMillis(): Long

fun defaultStartDateMillis(): Long = parseDateToMillis("2026-01-01") ?: 0L

fun defaultEndDateMillis(): Long = parseDateToMillis("2026-12-31")?.let { combineDateAndTime(it, 23, 59) + 59999 } ?: 0L

expect fun getWeekOfYear(millis: Long): Int

expect fun getYear(millis: Long): Int