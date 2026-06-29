package de.wobilix.mytimetagging

import platform.UIKit.UIDevice
import platform.Foundation.*
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.BetaInteropApi

class IOSPlatform: Platform {
    override val name: String = UIDevice.currentDevice.systemName() + " " + UIDevice.currentDevice.systemVersion
}

actual fun getPlatform(): Platform = IOSPlatform()

actual fun currentTimeMillis(): Long = (NSDate().timeIntervalSince1970 * 1000).toLong()

actual fun startOfTodayMillis(): Long {
    val calendar = NSCalendar.currentCalendar
    val startOfDay = calendar.startOfDayForDate(NSDate())
    return (startOfDay.timeIntervalSince1970 * 1000).toLong()
}

actual fun formatTimestamp(millis: Long): String {
    val date = NSDate.dateWithTimeIntervalSince1970(millis / 1000.0)
    val formatter = NSDateFormatter()
    formatter.dateFormat = "EEE yyyy-MM-dd HH:mm:ss"
    return formatter.stringFromDate(date)
}

actual fun formatDate(millis: Long): String {
    val date = NSDate.dateWithTimeIntervalSince1970(millis / 1000.0)
    val formatter = NSDateFormatter()
    formatter.dateFormat = "yyyy-MM-dd"
    return formatter.stringFromDate(date)
}

actual fun parseTimestamp(formatted: String): Long? {
    val formatter = NSDateFormatter()
    formatter.dateFormat = "EEE yyyy-MM-dd HH:mm:ss"
    val date = formatter.dateFromString(formatted) ?: return null
    return (date.timeIntervalSince1970 * 1000).toLong()
}

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
actual fun saveFileWithPicker(defaultFileName: String, content: String, onResult: (String?) -> Unit) {
    val paths = NSFileManager.defaultManager.URLsForDirectory(NSDocumentDirectory, NSUserDomainMask)
    val docUrl = paths.first() as NSURL
    val fileUrl = docUrl.URLByAppendingPathComponent(defaultFileName)!!
    
    val nsContent = NSString.create(string = content)
    nsContent.writeToURL(fileUrl, atomically = true, encoding = NSUTF8StringEncoding, error = null)
    onResult(fileUrl.path)
}
