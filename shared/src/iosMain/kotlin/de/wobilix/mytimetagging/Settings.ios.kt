package de.wobilix.mytimetagging

import platform.Foundation.NSUserDefaults
import platform.Foundation.NSNumber
import platform.Foundation.numberWithLongLong
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

actual open class Settings {
    private val defaults = NSUserDefaults.standardUserDefaults
    private val _halfDayDatesFlow by lazy { MutableStateFlow(getString("half_day_dates", "12-24, 12-31")) }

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
        if (key == "half_day_dates") {
            _halfDayDatesFlow.value = value
        }
    }

    actual open fun halfDayDatesFlow(): Flow<String> = _halfDayDatesFlow
}
