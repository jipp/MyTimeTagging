package de.wobilix.mytimetagging

import platform.UIKit.UIDevice
import platform.Foundation.*
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.useContents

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
    formatter.dateFormat = "yyyy-MM-dd HH:mm:ss"
    formatter.locale = NSLocale.localeWithLocaleIdentifier("en_US_POSIX")
    return formatter.stringFromDate(date)
}

actual fun formatDate(millis: Long): String {
    val date = NSDate.dateWithTimeIntervalSince1970(millis / 1000.0)
    val formatter = NSDateFormatter()
    formatter.dateFormat = "yyyy-MM-dd"
    return formatter.stringFromDate(date)
}

actual fun parseDateToMillis(formatted: String): Long? {
    val formatter = NSDateFormatter()
    formatter.dateFormat = "yyyy-MM-dd"
    formatter.locale = NSLocale.localeWithLocaleIdentifier("en_US_POSIX")
    val date = formatter.dateFromString(formatted) ?: return null
    return (date.timeIntervalSince1970 * 1000).toLong()
}

actual fun parseTimestamp(formatted: String): Long? {
    val formatter = NSDateFormatter()
    formatter.dateFormat = "yyyy-MM-dd HH:mm:ss"
    formatter.locale = NSLocale.localeWithLocaleIdentifier("en_US_POSIX")
    val date = formatter.dateFromString(formatted) ?: return null
    return (date.timeIntervalSince1970 * 1000).toLong()
}

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
actual fun saveFileToExportFolder(fileName: String, content: String): String? {
    val paths = NSSearchPathForDirectoriesInDomains(NSDocumentDirectory, NSUserDomainMask, true)
    val documentsDir = paths.firstOrNull() as? String ?: return null
    val exportDir = "$documentsDir/MyTimeTagging"
    
    val fileManager = NSFileManager.defaultManager
    if (!fileManager.fileExistsAtPath(exportDir)) {
        fileManager.createDirectoryAtPath(exportDir, withIntermediateDirectories = true, attributes = null, error = null)
    }
    
    val filePath = "$exportDir/$fileName"
    val nsContent = NSString.create(string = content)
    val success = nsContent.writeToFile(filePath, atomically = true, encoding = NSUTF8StringEncoding, error = null)
    
    return if (success) filePath else null
}

actual fun isWeekday(millis: Long): Boolean {
    val date = NSDate.dateWithTimeIntervalSince1970(millis / 1000.0)
    val calendar = NSCalendar.currentCalendar
    val weekday = calendar.component(NSCalendarUnitWeekday, fromDate = date)
    // NSCalendar: 1 = Sunday, 7 = Saturday
    return weekday != 1L && weekday != 7L
}

actual fun getHourOfDay(millis: Long): Int {
    val date = NSDate.dateWithTimeIntervalSince1970(millis / 1000.0)
    val calendar = NSCalendar.currentCalendar
    return calendar.component(NSCalendarUnitHour, fromDate = date).toInt()
}

actual fun getMinuteOfHour(millis: Long): Int {
    val date = NSDate.dateWithTimeIntervalSince1970(millis / 1000.0)
    val calendar = NSCalendar.currentCalendar
    return calendar.component(NSCalendarUnitMinute, fromDate = date).toInt()
}

actual fun combineDateAndTime(dateMillis: Long, hour: Int, minute: Int): Long {
    val date = NSDate.dateWithTimeIntervalSince1970(dateMillis / 1000.0)
    val calendar = NSCalendar.currentCalendar
    val units = NSCalendarUnitYear or NSCalendarUnitMonth or NSCalendarUnitDay
    val components = calendar.components(units, fromDate = date)
    components.setHour(hour.toLong())
    components.setMinute(minute.toLong())
    components.setSecond(0)
    val combined = calendar.dateFromComponents(components) ?: return dateMillis
    return (combined.timeIntervalSince1970 * 1000).toLong()
}

actual fun startOfMonthMillis(): Long {
    val calendar = NSCalendar.currentCalendar
    val now = NSDate()
    val units = NSCalendarUnitYear or NSCalendarUnitMonth
    val components = calendar.components(units, fromDate = now)
    components.setDay(1)
    components.setHour(0)
    components.setMinute(0)
    components.setSecond(0)
    val startOfMonth = calendar.dateFromComponents(components) ?: return currentTimeMillis()
    return (startOfMonth.timeIntervalSince1970 * 1000).toLong()
}

@OptIn(ExperimentalForeignApi::class)
actual fun endOfMonthMillis(): Long {
    val calendar = NSCalendar.currentCalendar
    val now = NSDate()
    val units = NSCalendarUnitYear or NSCalendarUnitMonth
    val components = calendar.components(units, fromDate = now)
    val daysInMonth = calendar.rangeOfUnit(NSCalendarUnitDay, inUnit = NSCalendarUnitMonth, forDate = now).useContents { length.toInt() }
    components.setDay(daysInMonth.toLong())
    components.setHour(23)
    components.setMinute(59)
    components.setSecond(59)
    val endOfMonth = calendar.dateFromComponents(components) ?: return currentTimeMillis()
    return (endOfMonth.timeIntervalSince1970 * 1000).toLong()
}

actual fun getWeekOfYear(millis: Long): Int {
    val date = NSDate.dateWithTimeIntervalSince1970(millis / 1000.0)
    val calendar = NSCalendar(NSCalendarIdentifierISO8601)
    return calendar.component(NSCalendarUnitWeekOfYear, fromDate = date).toInt()
}

actual fun getYear(millis: Long): Int {
    val date = NSDate.dateWithTimeIntervalSince1970(millis / 1000.0)
    val calendar = NSCalendar.currentCalendar
    return calendar.component(NSCalendarUnitYear, fromDate = date).toInt()
}