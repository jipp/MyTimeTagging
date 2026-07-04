package de.wobilix.mytimetagging

import platform.Foundation.NSUserDefaults
import platform.Foundation.NSNumber
import platform.Foundation.numberWithLongLong

actual open class Settings {
    private val defaults = NSUserDefaults.standardUserDefaults

    actual open fun getLong(key: String, defaultValue: Long): Long {
        val obj = defaults.objectForKey(key)
        return if (obj != null) {
            (obj as? NSNumber)?.longLongValue ?: defaultValue
        } else {
            defaultValue
        }
    }

    actual open fun putLong(key: String, value: Long) {
        defaults.setObject(NSNumber.numberWithLongLong(value), forKey = key)
    }

    actual open fun getString(key: String, defaultValue: String): String {
        return defaults.stringForKey(key) ?: defaultValue
    }

    actual open fun putString(key: String, value: String) {
        defaults.setObject(value, forKey = key)
    }
}
