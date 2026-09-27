package de.wobilix.mytimetagging

import platform.UIKit.*
import platform.Foundation.*
import platform.UniformTypeIdentifiers.UTTypeJSON
import platform.darwin.NSObject
import kotlinx.cinterop.*
import kotlinx.coroutines.CompletableDeferred

actual fun getPlatformType(): PlatformType = PlatformType.IOS

actual fun currentTimeMillis(): Long = (NSDate().timeIntervalSince1970 * 1000).toLong()

// Cached NSDateFormatter instances — NSDateFormatter is expensive to create (~50-100μs each)
private val timestampFormatter = NSDateFormatter().apply {
    val lang = NSLocale.currentLocale.languageCode
    dateFormat = if (lang == "de") "d. MMM yyyy, HH:mm" else "MMM d, yyyy, h:mm a"
    locale = NSLocale.currentLocale
}

private val exportFormatter = NSDateFormatter().apply {
    dateFormat = "dd.MM.yyyy, HH:mm"
    locale = NSLocale.localeWithLocaleIdentifier("en_US_POSIX")
}

private val timeOnlyFormatter = NSDateFormatter().apply {
    dateStyle = NSDateFormatterNoStyle
    timeStyle = NSDateFormatterShortStyle
    locale = NSLocale.currentLocale
}

private val dateOnlyFormatter = NSDateFormatter().apply {
    val lang = NSLocale.currentLocale.languageCode
    dateFormat = if (lang == "de") "d. MMM yyyy" else "MMM d, yyyy"
    locale = NSLocale.currentLocale
}

private val yyyymmddFormatter = NSDateFormatter().apply {
    dateFormat = "yyyyMMdd"
}

private val dateWithWeekdayFormatter = NSDateFormatter().apply {
    val lang = NSLocale.currentLocale.languageCode
    dateFormat = if (lang == "de") "EEE, d. MMM yyyy" else "EEE, MMM d, yyyy"
    locale = NSLocale.currentLocale
}

private val parseDateFormatter = NSDateFormatter().apply {
    dateFormat = "yyyy-MM-dd"
    locale = NSLocale.localeWithLocaleIdentifier("en_US_POSIX")
}

actual fun startOfTodayMillis(): Long {
    val calendar = NSCalendar.currentCalendar
    val startOfDay = calendar.startOfDayForDate(NSDate())
    return (startOfDay.timeIntervalSince1970 * 1000).toLong()
}

actual fun formatTimestamp(millis: Long): String {
    val date = NSDate.dateWithTimeIntervalSince1970(millis / 1000.0)
    return timestampFormatter.stringFromDate(date)
}

actual fun formatTimestampExport(millis: Long): String {
    val date = NSDate.dateWithTimeIntervalSince1970(millis / 1000.0)
    return exportFormatter.stringFromDate(date)
}

actual fun formatTime(millis: Long): String {
    val date = NSDate.dateWithTimeIntervalSince1970(millis / 1000.0)
    return timeOnlyFormatter.stringFromDate(date)
}

actual fun formatTimeWith24h(millis: Long, isEndOfSession: Boolean): String {
    val date = NSDate.dateWithTimeIntervalSince1970(millis / 1000.0)
    val calendar = NSCalendar.currentCalendar
    val hour = calendar.component(NSCalendarUnitHour, fromDate = date)
    val minute = calendar.component(NSCalendarUnitMinute, fromDate = date)

    return if (isEndOfSession && hour == 0L && minute == 0L && millis > 0) {
        "24:00"
    } else {
        formatTime(millis)
    }
}

actual fun formatDate(millis: Long): String {
    val date = NSDate.dateWithTimeIntervalSince1970(millis / 1000.0)
    return dateOnlyFormatter.stringFromDate(date)
}

actual fun formatDateYYYYMMDD(millis: Long): String {
    val date = NSDate.dateWithTimeIntervalSince1970(millis / 1000.0)
    return yyyymmddFormatter.stringFromDate(date)
}

actual fun formatDateWithWeekday(millis: Long): String {
    val date = NSDate.dateWithTimeIntervalSince1970(millis / 1000.0)
    return dateWithWeekdayFormatter.stringFromDate(date)
}

actual fun parseDateToMillis(formatted: String): Long? {
    val date = parseDateFormatter.dateFromString(formatted) ?: return null
    return (date.timeIntervalSince1970 * 1000).toLong()
}

actual fun parseTimestamp(formatted: String, contextYear: Int?, contextMonth: Int?): Long? {
    // Use cached formatters for common patterns
    for (formatter in parseTimestampFormatters) {
        val date = formatter.dateFromString(formatted)
        if (date != null) return (date.timeIntervalSince1970 * 1000).toLong()
    }

    // Try locale-aware medium/short format (matches current export format)
    val localeDate = timestampFormatter.dateFromString(formatted)
    if (localeDate != null) return (localeDate.timeIntervalSince1970 * 1000).toLong()
    
    // Flexible pattern fallback for iOS
    val flexibleRegex = Regex("""(?i)(?:[a-z]{2,3}\.?\s*)?(\d{1,2})\.\s*(?:(\d{1,2})\.\s*)?(\d{1,2}):(\d{2})(?::(\d{2}))?""")
    val match = flexibleRegex.find(formatted)
    if (match != null) {
        try {
            val day = match.groupValues[1].toLong()
            val monthStr = match.groupValues[2]
            val hour = match.groupValues[3].toLong()
            val minute = match.groupValues[4].toLong()
            val secondStr = match.groupValues[5]

            val calendar = NSCalendar.currentCalendar
            val components = calendar.components(
                NSCalendarUnitYear or NSCalendarUnitMonth or NSCalendarUnitDay,
                fromDate = NSDate()
            )
            if (contextYear != null) components.setYear(contextYear.toLong())
            if (contextMonth != null) components.setMonth(contextMonth.toLong())
            
            if (monthStr.isNotEmpty()) {
                components.setMonth(monthStr.toLong())
            }
            components.setDay(day)
            components.setHour(hour)
            components.setMinute(minute)
            components.setSecond(if (secondStr.isNotEmpty()) secondStr.toLong() else 0L)
            
            val date = calendar.dateFromComponents(components)
            if (date != null) return (date.timeIntervalSince1970 * 1000).toLong()
        } catch (_: Exception) {}
    }

    return formatted.toLongOrNull()
}

// Cached formatters for parseTimestamp patterns
private val parseTimestampFormatters = listOf(
    "yyyy-MM-dd HH:mm:ss",
    "yyyy-MM-dd'T'HH:mm:ss",
    "yyyy-MM-dd HH:mm",
    "yyyy-MM-dd",
    "dd.MM.yyyy, HH:mm:ss",
    "dd.MM.yyyy, HH:mm",
    "dd.MM.yyyy HH:mm:ss",
    "dd.MM.yyyy HH:mm",
    "dd.MM.yyyy"
).map { pattern ->
    NSDateFormatter().apply {
        dateFormat = pattern
        locale = NSLocale.localeWithLocaleIdentifier("en_US_POSIX")
    }
}

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
actual fun saveFileToExportFolder(fileName: String, content: String, folderPath: String?): String? {
    if (folderPath != null && folderPath.startsWith("ios-bookmark:")) {
        val base64 = folderPath.removePrefix("ios-bookmark:")
        val bookmarkData = NSData.create(base64EncodedString = base64, options = 0UL)
        if (bookmarkData != null) {
            val url = memScoped {
                val isStale = alloc<BooleanVar>()
                NSURL.URLByResolvingBookmarkData(
                    bookmarkData = bookmarkData,
                    options = NSURLBookmarkResolutionWithSecurityScope,
                    relativeToURL = null,
                    bookmarkDataIsStale = isStale.ptr,
                    error = null
                )
            }
            if (url != null) {
                val isSecurityScoped = url.startAccessingSecurityScopedResource()
                try {
                    val fileUrl = url.URLByAppendingPathComponent(fileName)
                    if (fileUrl != null) {
                        val nsContent = NSString.create(string = content)
                        val success = nsContent.writeToURL(fileUrl, atomically = true, encoding = NSUTF8StringEncoding, error = null)
                        if (success) return fileUrl.path
                    }
                } catch (_: Exception) {
                } finally {
                    if (isSecurityScoped) url.stopAccessingSecurityScopedResource()
                }
            }
        }
    }

    val exportDir = if (!folderPath.isNullOrBlank() && !folderPath.startsWith("ios-bookmark:")) {
        folderPath
    } else {
        val paths = NSSearchPathForDirectoriesInDomains(NSDocumentDirectory, NSUserDomainMask, true)
        val documentsDir = paths.firstOrNull() as? String ?: return null
        "$documentsDir/MyTimeTagging"
    }
    
    val fileManager = NSFileManager.defaultManager
    if (!fileManager.fileExistsAtPath(exportDir)) {
        fileManager.createDirectoryAtPath(exportDir, withIntermediateDirectories = true, attributes = null, error = null)
    }
    
    val filePath = if (exportDir.endsWith("/")) "$exportDir$fileName" else "$exportDir/$fileName"
    val nsContent = NSString.create(string = content)
    val success = nsContent.writeToFile(filePath, atomically = true, encoding = NSUTF8StringEncoding, error = null)
    
    return if (success) filePath else null
}

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
actual suspend fun pickFileAndReadContent(): FileData? {
    val window = UIApplication.sharedApplication.keyWindow 
        ?: UIApplication.sharedApplication.windows.firstOrNull { (it as UIWindow).isKeyWindow() } as? UIWindow
    val rootViewController = window?.rootViewController ?: return null
    
    val deferred = CompletableDeferred<FileData?>()

    val picker = UIDocumentPickerViewController(forOpeningContentTypes = listOf(UTTypeJSON), asCopy = true)
    
    // Create the delegate and keep a strong reference to it
    val delegate = object : NSObject(), UIDocumentPickerDelegateProtocol {
        override fun documentPicker(controller: UIDocumentPickerViewController, didPickDocumentsAtURLs: List<*>) {
            val url = didPickDocumentsAtURLs.firstOrNull() as? NSURL
            if (url != null) {
                val shouldStopAccessing = url.startAccessingSecurityScopedResource()
                try {
                    val data = NSData.dataWithContentsOfURL(url)
                    if (data != null) {
                        val content = NSString.create(data = data, encoding = NSUTF8StringEncoding)?.toString() ?: ""
                        val name = url.lastPathComponent ?: "imported.json"
                        deferred.complete(FileData(name, content))
                    } else {
                        deferred.complete(null)
                    }
                } catch (_: Exception) {
                    deferred.complete(null)
                } finally {
                    if (shouldStopAccessing) url.stopAccessingSecurityScopedResource()
                }
            } else {
                deferred.complete(null)
            }
        }

        override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) {
            deferred.complete(null)
        }
    }

    picker.delegate = delegate
    rootViewController.presentViewController(picker, animated = true, completion = null)
    
    // Wait for the result. The 'delegate' is captured by this block and kept alive.
    val result = try {
        deferred.await()
    } finally {
        // This ensures the delegate is not collected until await finishes
        delegate.description 
    }
    return result
}

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
actual suspend fun pickFolder(): String? {
    val window = UIApplication.sharedApplication.keyWindow 
        ?: UIApplication.sharedApplication.windows.firstOrNull { (it as UIWindow).isKeyWindow() } as? UIWindow
    val rootViewController = window?.rootViewController ?: return null
    
    val deferred = CompletableDeferred<String?>()

    // UTTypeFolder is available in iOS 14+
    val picker = UIDocumentPickerViewController(forOpeningContentTypes = listOf(platform.UniformTypeIdentifiers.UTTypeFolder), asCopy = false)
    
    val delegate = object : NSObject(), UIDocumentPickerDelegateProtocol {
        override fun documentPicker(controller: UIDocumentPickerViewController, didPickDocumentsAtURLs: List<*>) {
            val url = didPickDocumentsAtURLs.firstOrNull() as? NSURL
            if (url != null) {
                val isSecurityScoped = url.startAccessingSecurityScopedResource()
                try {
                    val bookmarkData = url.bookmarkDataWithOptions(
                        options = NSURLBookmarkCreationWithSecurityScope,
                        includingResourceValuesForKeys = null,
                        relativeToURL = null,
                        error = null
                    )
                    if (bookmarkData != null) {
                        val base64 = bookmarkData.base64EncodedStringWithOptions(0UL)
                        deferred.complete("ios-bookmark:$base64")
                    } else {
                        deferred.complete(url.path)
                    }
                } catch (_: Exception) {
                    deferred.complete(url.path)
                } finally {
                    if (isSecurityScoped) url.stopAccessingSecurityScopedResource()
                }
            } else {
                deferred.complete(null)
            }
        }

        override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) {
            deferred.complete(null)
        }
    }

    picker.delegate = delegate
    rootViewController.presentViewController(picker, animated = true, completion = null)
    
    val result = try {
        deferred.await()
    } finally {
        delegate.description 
    }
    return result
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
    components.setSecond(0L)
    components.setNanosecond(0L)
    val combined = calendar.dateFromComponents(components) ?: return dateMillis
    return (combined.timeIntervalSince1970 * 1000).toLong()
}

actual fun startOfMonthMillis(): Long = startOfMonthForPlatform(currentTimeMillis())

@OptIn(ExperimentalForeignApi::class)
actual fun endOfMonthMillis(): Long = endOfMonthForPlatform(currentTimeMillis())

actual fun startOfMonthForPlatform(millis: Long): Long {
    val date = NSDate.dateWithTimeIntervalSince1970(millis / 1000.0)
    val calendar = NSCalendar.currentCalendar
    val components = calendar.components(NSCalendarUnitYear or NSCalendarUnitMonth, fromDate = date)
    components.setDay(1L)
    components.setHour(0L)
    components.setMinute(0L)
    components.setSecond(0L)
    components.setNanosecond(0L)
    val startOfMonth = calendar.dateFromComponents(components) ?: return millis
    return (startOfMonth.timeIntervalSince1970 * 1000).toLong()
}

@OptIn(ExperimentalForeignApi::class)
actual fun endOfMonthForPlatform(millis: Long): Long {
    val date = NSDate.dateWithTimeIntervalSince1970(millis / 1000.0)
    val calendar = NSCalendar.currentCalendar
    val components = calendar.components(NSCalendarUnitYear or NSCalendarUnitMonth, fromDate = date)
    val daysInMonth = calendar.rangeOfUnit(NSCalendarUnitDay, inUnit = NSCalendarUnitMonth, forDate = date).useContents { length.toInt() }
    components.setDay(daysInMonth.toLong())
    components.setHour(0L)
    components.setMinute(0L)
    components.setSecond(0L)
    components.setNanosecond(0L)
    val startOfLastDay = calendar.dateFromComponents(components) ?: return millis
    return (startOfLastDay.timeIntervalSince1970 * 1000).toLong() + 24 * 3600 * 1000L
}

actual fun getWeekOfYear(millis: Long): Int {
    val date = NSDate.dateWithTimeIntervalSince1970(millis / 1000.0)
    val calendar = NSCalendar(NSCalendarIdentifierISO8601)
    return calendar.component(NSCalendarUnitWeekOfYear, fromDate = date).toInt()
}

actual fun getWeekYear(millis: Long): Int {
    val date = NSDate.dateWithTimeIntervalSince1970(millis / 1000.0)
    val calendar = NSCalendar(NSCalendarIdentifierISO8601)
    return calendar.component(NSCalendarUnitYearForWeekOfYear, fromDate = date).toInt()
}

actual fun getYear(millis: Long): Int {
    val date = NSDate.dateWithTimeIntervalSince1970(millis / 1000.0)
    val calendar = NSCalendar.currentCalendar
    return calendar.component(NSCalendarUnitYear, fromDate = date).toInt()
}

actual fun getMonth(millis: Long): Int {
    val date = NSDate.dateWithTimeIntervalSince1970(millis / 1000.0)
    val calendar = NSCalendar.currentCalendar
    return calendar.component(NSCalendarUnitMonth, fromDate = date).toInt()
}

actual fun getDayOfMonth(millis: Long): Int {
    val date = NSDate.dateWithTimeIntervalSince1970(millis / 1000.0)
    val calendar = NSCalendar.currentCalendar
    return calendar.component(NSCalendarUnitDay, fromDate = date).toInt()
}