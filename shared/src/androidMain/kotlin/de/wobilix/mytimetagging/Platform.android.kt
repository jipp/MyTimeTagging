package de.wobilix.mytimetagging

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

var appContext: Context? = null
var fileSaverLauncher: ((String, String, (String?) -> Unit) -> Unit)? = null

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
    SimpleDateFormat("EEE yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(millis))

actual fun formatDate(millis: Long): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(millis))

actual fun parseTimestamp(formatted: String): Long? = try {
    SimpleDateFormat("EEE yyyy-MM-dd HH:mm:ss", Locale.getDefault()).parse(formatted)?.time
} catch (_: Exception) { null }

actual fun saveFileWithPicker(defaultFileName: String, content: String, onResult: (String?) -> Unit) {
    fileSaverLauncher?.invoke(defaultFileName, content, onResult) ?: onResult(null)
}
