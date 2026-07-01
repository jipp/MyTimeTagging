package de.wobilix.mytimetagging

import android.content.Context
import android.os.Build
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

var appContext: Context? = null

class AndroidPlatform : Platform {
    override val name: String = "Android ${Build.VERSION.SDK_INT}"
}

actual fun getPlatform(): Platform = AndroidPlatform()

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
    SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ROOT).format(Date(millis))

actual fun formatDate(millis: Long): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date(millis))

actual fun parseDateToMillis(formatted: String): Long? = try {
    SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).parse(formatted)?.time
} catch (_: Exception) { null }

actual fun parseTimestamp(formatted: String): Long? = try {
    SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ROOT).parse(formatted)?.time
} catch (_: Exception) { null }

actual fun saveFileToExportFolder(fileName: String, content: String): String? {
    val context = appContext ?: return null
    val exportDir = java.io.File(context.getExternalFilesDir(null), "MyTimeTagging")
    if (!exportDir.exists()) exportDir.mkdirs()
    val file = java.io.File(exportDir, fileName)
    return try {
        file.writeText(content)
        file.absolutePath
    } catch (_: Exception) {
        null
    }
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
    cal.set(Calendar.HOUR_OF_DAY, hour)
    cal.set(Calendar.MINUTE, minute)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}

actual fun startOfMonthMillis(): Long {
    val cal = Calendar.getInstance()
    cal.set(Calendar.DAY_OF_MONTH, 1)
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}

actual fun endOfMonthMillis(): Long {
    val cal = Calendar.getInstance()
    cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
    cal.set(Calendar.HOUR_OF_DAY, 23)
    cal.set(Calendar.MINUTE, 59)
    cal.set(Calendar.SECOND, 59)
    cal.set(Calendar.MILLISECOND, 999)
    return cal.timeInMillis
}

actual fun getWeekOfYear(millis: Long): Int {
    val cal = Calendar.getInstance()
    cal.timeInMillis = millis
    cal.firstDayOfWeek = Calendar.MONDAY
    cal.minimalDaysInFirstWeek = 4
    return cal.get(Calendar.WEEK_OF_YEAR)
}

actual fun getYear(millis: Long): Int {
    val cal = Calendar.getInstance()
    cal.timeInMillis = millis
    return cal.get(Calendar.YEAR)
}