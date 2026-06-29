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
    val tempDir = NSTemporaryDirectory()
    val filePath = tempDir + defaultFileName
    val fileUrl = NSURL.fileURLWithPath(filePath)
    
    val nsContent = NSString.create(string = content)
    val success = nsContent.writeToURL(url = fileUrl, atomically = true, encoding = NSUTF8StringEncoding, error = null)
    
    if (success) {
        platform.darwin.dispatch_async(platform.darwin.dispatch_get_main_queue()) {
            val controller = platform.UIKit.UIActivityViewController(
                activityItems = listOf(fileUrl),
                applicationActivities = null
            )
            
            val window = platform.UIKit.UIApplication.sharedApplication.keyWindow
            var topController = window?.rootViewController
            while (topController?.presentedViewController != null) {
                topController = topController.presentedViewController
            }
            
            // iPad support using the value method instead of property if property access fails
            val popover = controller.valueForKey("popoverPresentationController") as? platform.UIKit.UIPopoverPresentationController
            popover?.let {
                it.sourceView = topController?.view
                it.sourceRect = platform.CoreGraphics.CGRectMake(0.0, 0.0, 0.0, 0.0)
            }
            
            topController?.presentViewController(controller, animated = true, completion = null)
        }
        onResult(fileUrl.path)
    } else {
        onResult(null)
    }
}
