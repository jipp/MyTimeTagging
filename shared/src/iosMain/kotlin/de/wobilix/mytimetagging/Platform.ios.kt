package de.wobilix.mytimetagging

import platform.UIKit.UIDevice
import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.NSUserDomainMask
import platform.Foundation.timeIntervalSince1970
import platform.Foundation.writeToFile

class IOSPlatform: Platform {
    override val name: String = UIDevice.currentDevice.systemName() + " " + UIDevice.currentDevice.systemVersion
}

actual fun getPlatform(): Platform = IOSPlatform()

actual fun currentTimeMillis(): Long = (NSDate().timeIntervalSince1970 * 1000).toLong()

actual fun startOfTodayMillis(): Long {
    val calendar = platform.Foundation.NSCalendar.currentCalendar
    val startOfDay = calendar.startOfDayForDate(NSDate())
    return (startOfDay.timeIntervalSince1970 * 1000).toLong()
}

actual fun formatTimestamp(millis: Long): String {
    val date = NSDate(timeIntervalSince1970 = millis / 1000.0)
    val formatter = NSDateFormatter()
    formatter.dateFormat = "EEE yyyy-MM-dd HH:mm:ss"
    return formatter.stringFromDate(date)
}

actual fun parseTimestamp(formatted: String): Long? {
    val formatter = NSDateFormatter()
    formatter.dateFormat = "EEE yyyy-MM-dd HH:mm:ss"
    val date = formatter.dateFromString(formatted) ?: return null
    return (date.timeIntervalSince1970 * 1000).toLong()
}

actual fun saveFileWithPicker(defaultFileName: String, content: String, onResult: (String?) -> Unit) {
    val paths = NSFileManager.defaultManager.URLsForDirectory(NSDocumentDirectory, NSUserDomainMask)
    val docDir = (paths.first() as platform.Foundation.NSURL).path!!
    val filePath = "$docDir/$defaultFileName"
    (content as NSString).writeToFile(filePath, atomically = true, encoding = NSUTF8StringEncoding, error = null)
    onResult(filePath)
}
