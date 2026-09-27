package de.wobilix.mytimetagging

import kotlinx.coroutines.CompletableDeferred
import java.io.File
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import javax.swing.SwingUtilities

actual fun getPlatformType(): PlatformType = PlatformType.Desktop

actual fun currentTimeMillis(): Long = System.currentTimeMillis()

actual fun startOfTodayMillis(): Long {
    val cal = Calendar.getInstance()
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}

actual fun formatTimestamp(millis: Long): String =
    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, Locale.getDefault()).format(Date(millis))

actual fun formatTimestampExport(millis: Long): String =
    SimpleDateFormat("dd.MM.yyyy, HH:mm", Locale.ROOT).format(Date(millis))

actual fun formatTime(millis: Long): String =
    DateFormat.getTimeInstance(DateFormat.SHORT, Locale.getDefault()).format(Date(millis))

actual fun formatTimeWith24h(millis: Long, isEndOfSession: Boolean): String {
    val cal = Calendar.getInstance()
    cal.timeInMillis = millis
    val hour = cal.get(Calendar.HOUR_OF_DAY)
    val minute = cal.get(Calendar.MINUTE)
    
    return if (isEndOfSession && hour == 0 && minute == 0 && millis > 0) {
        "24:00"
    } else {
        formatTime(millis)
    }
}

actual fun formatDate(millis: Long): String {
    val pattern = if (Locale.getDefault().language == "de") "d. MMM yyyy" else "MMM d, yyyy"
    return SimpleDateFormat(pattern, Locale.getDefault()).format(Date(millis))
}

actual fun formatDateYYYYMMDD(millis: Long): String =
    SimpleDateFormat("yyyyMMdd", Locale.ROOT).format(Date(millis))

actual fun formatDateWithWeekday(millis: Long): String {
    // We use a pattern that includes the abbreviated weekday (EEE)
    // DateFormat.MEDIUM doesn't include it.
    val pattern = if (Locale.getDefault().language == "de") "EEE, d. MMM yyyy" else "EEE, MMM d, yyyy"
    return SimpleDateFormat(pattern, Locale.getDefault()).format(Date(millis))
}

actual fun parseDateToMillis(formatted: String): Long? = try {
    SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).parse(formatted)?.time
} catch (_: Exception) { null }

actual fun parseTimestamp(formatted: String, contextYear: Int?, contextMonth: Int?): Long? {
    val patterns = listOf(
        "yyyy-MM-dd HH:mm:ss",
        "yyyy-MM-dd'T'HH:mm:ss",
        "yyyy-MM-dd HH:mm",
        "yyyy-MM-dd",
        "dd.MM.yyyy, HH:mm:ss",
        "dd.MM.yyyy, HH:mm",
        "dd.MM.yyyy HH:mm:ss",
        "dd.MM.yyyy HH:mm",
        "dd.MM.yyyy"
    )
    for (pattern in patterns) {
        try {
            val sdf = SimpleDateFormat(pattern, Locale.ROOT)
            val date = sdf.parse(formatted)
            if (date != null) return date.time
        } catch (_: Exception) { }
    }

    // Try locale-aware medium/short format (matches current export format)
    try {
        val date = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, Locale.getDefault()).parse(formatted)
        if (date != null) return date.time
    } catch (_: Exception) { }

    // Try flexible pattern: [Weekday] Day. [Month.] Hour:Minute[:Second]
    // Example: "Mo. 02. 08:59" or "02.08. 08:59:15"
    val flexibleRegex = Regex("""(?i)(?:[a-z]{2,3}\.?\s*)?(\d{1,2})\.\s*(?:(\d{1,2})\.\s*)?(\d{1,2}):(\d{2})(?::(\d{2}))?""")
    val match = flexibleRegex.find(formatted)
    if (match != null) {
        try {
            val day = match.groupValues[1].toInt()
            val monthStr = match.groupValues[2]
            val hour = match.groupValues[3].toInt()
            val minute = match.groupValues[4].toInt()
            val secondStr = match.groupValues[5]

            val cal = Calendar.getInstance()
            if (contextYear != null) cal.set(Calendar.YEAR, contextYear)
            if (contextMonth != null) cal.set(Calendar.MONTH, contextMonth - 1)

            if (monthStr.isNotEmpty()) {
                cal.set(Calendar.MONTH, monthStr.toInt() - 1)
            }
            cal.set(Calendar.DAY_OF_MONTH, day)
            cal.set(Calendar.HOUR_OF_DAY, hour)
            cal.set(Calendar.MINUTE, minute)
            cal.set(Calendar.SECOND, if (secondStr.isNotEmpty()) secondStr.toInt() else 0)
            cal.set(Calendar.MILLISECOND, 0)
            return cal.timeInMillis
        } catch (_: Exception) {}
    }

    return formatted.toLongOrNull()
}

actual fun saveFileToExportFolder(fileName: String, content: String, folderPath: String?): String? {
    val exportDir = if (!folderPath.isNullOrBlank()) {
        File(folderPath)
    } else {
        File(System.getProperty("user.home"), "MyTimeTagging")
    }
    if (!exportDir.exists()) exportDir.mkdirs()
    val file = File(exportDir, fileName)
    return try {
        file.writeText(content)
        file.absolutePath
    } catch (_: Exception) {
        null
    }
}

actual suspend fun pickFileAndReadContent(): FileData? {
    val deferred = CompletableDeferred<FileData?>()
    SwingUtilities.invokeLater {
        val chooser = javax.swing.JFileChooser()
        val result = chooser.showOpenDialog(null)
        if (result == javax.swing.JFileChooser.APPROVE_OPTION) {
            val file = chooser.selectedFile
            deferred.complete(FileData(file.name, file.readText()))
        } else {
            deferred.complete(null)
        }
    }
    return deferred.await()
}

actual suspend fun pickFolder(): String? {
    val deferred = CompletableDeferred<String?>()
    SwingUtilities.invokeLater {
        val chooser = javax.swing.JFileChooser().apply {
            fileSelectionMode = javax.swing.JFileChooser.DIRECTORIES_ONLY
        }
        val result = chooser.showOpenDialog(null)
        if (result == javax.swing.JFileChooser.APPROVE_OPTION) {
            deferred.complete(chooser.selectedFile.absolutePath)
        } else {
            deferred.complete(null)
        }
    }
    return deferred.await()
}

actual fun isWeekday(millis: Long): Boolean {
    val cal = Calendar.getInstance()
    cal.timeInMillis = millis
    val day = cal.get(Calendar.DAY_OF_WEEK)
    return day != Calendar.SATURDAY && day != Calendar.SUNDAY
}

actual fun getHourOfDay(millis: Long): Int {
    val cal = Calendar.getInstance()
    cal.timeInMillis = millis
    return cal.get(Calendar.HOUR_OF_DAY)
}

actual fun getMinuteOfHour(millis: Long): Int {
    val cal = Calendar.getInstance()
    cal.timeInMillis = millis
    return cal.get(Calendar.MINUTE)
}

actual fun combineDateAndTime(dateMillis: Long, hour: Int, minute: Int): Long {
    val cal = Calendar.getInstance()
    cal.timeInMillis = dateMillis
    val y = cal.get(Calendar.YEAR)
    val m = cal.get(Calendar.MONTH)
    val d = cal.get(Calendar.DAY_OF_MONTH)
    
    cal.clear()
    cal.set(y, m, d, hour, minute, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}

actual fun startOfMonthMillis(): Long = startOfMonthForPlatform(currentTimeMillis())

actual fun endOfMonthMillis(): Long = endOfMonthForPlatform(currentTimeMillis())

actual fun startOfMonthForPlatform(millis: Long): Long {
    val cal = Calendar.getInstance()
    cal.timeInMillis = millis
    val y = cal.get(Calendar.YEAR)
    val m = cal.get(Calendar.MONTH)
    cal.clear()
    cal.set(y, m, 1, 0, 0, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}

actual fun endOfMonthForPlatform(millis: Long): Long {
    val cal = Calendar.getInstance()
    cal.timeInMillis = millis
    val y = cal.get(Calendar.YEAR)
    val m = cal.get(Calendar.MONTH)
    val lastDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    cal.clear()
    cal.set(y, m, lastDay, 0, 0, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis + 24 * 3600 * 1000L
}

actual fun getWeekOfYear(millis: Long): Int {
    val cal = Calendar.getInstance()
    cal.timeInMillis = millis
    cal.firstDayOfWeek = Calendar.MONDAY
    cal.minimalDaysInFirstWeek = 4
    return cal.get(Calendar.WEEK_OF_YEAR)
}

actual fun getWeekYear(millis: Long): Int {
    val cal = Calendar.getInstance()
    cal.timeInMillis = millis
    cal.firstDayOfWeek = Calendar.MONDAY
    cal.minimalDaysInFirstWeek = 4
    return cal.weekYear
}

actual fun getYear(millis: Long): Int {
    val cal = Calendar.getInstance()
    cal.timeInMillis = millis
    return cal.get(Calendar.YEAR)
}

actual fun getMonth(millis: Long): Int {
    val cal = Calendar.getInstance()
    cal.timeInMillis = millis
    return cal.get(Calendar.MONTH) + 1
}

actual fun getDayOfMonth(millis: Long): Int {
    val cal = Calendar.getInstance()
    cal.timeInMillis = millis
    return cal.get(Calendar.DAY_OF_MONTH)
}