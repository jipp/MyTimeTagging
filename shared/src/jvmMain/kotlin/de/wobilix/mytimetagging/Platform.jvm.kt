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
    SimpleDateFormat("EEE yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(millis))

actual fun formatDate(millis: Long): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(millis))

actual fun parseTimestamp(formatted: String): Long? = try {
    SimpleDateFormat("EEE yyyy-MM-dd HH:mm:ss", Locale.getDefault()).parse(formatted)?.time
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
