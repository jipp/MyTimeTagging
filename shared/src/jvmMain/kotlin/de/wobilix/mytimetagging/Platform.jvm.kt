package de.wobilix.mytimetagging

import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import javax.swing.JFileChooser
import javax.swing.filechooser.FileNameExtensionFilter

class JVMPlatform: Platform {
    override val name: String = "Java ${System.getProperty("java.version")}"
}

actual fun getPlatform(): Platform = JVMPlatform()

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

actual fun parseTimestamp(formatted: String): Long? = try {
    SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ROOT).parse(formatted)?.time
} catch (_: Exception) { null }

actual fun saveFileWithPicker(defaultFileName: String, content: String, onResult: (String?) -> Unit) {
    val chooser = JFileChooser().apply {
        dialogTitle = "Export Data"
        selectedFile = File(defaultFileName)
        fileFilter = FileNameExtensionFilter("JSON files", "json")
    }
    val result = chooser.showSaveDialog(null)
    if (result == JFileChooser.APPROVE_OPTION) {
        val file = chooser.selectedFile
        file.writeText(content)
        onResult(file.absolutePath)
    } else {
        onResult(null)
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
