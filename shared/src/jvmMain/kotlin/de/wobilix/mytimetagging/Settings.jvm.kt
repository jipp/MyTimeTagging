package de.wobilix.mytimetagging

import java.util.prefs.Preferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

actual open class Settings {
    private val prefs by lazy { try { Preferences.userNodeForPackage(Settings::class.java) } catch (_: Exception) { null } }
    private val _halfDayDatesFlow by lazy { MutableStateFlow(getString("half_day_dates", "12-24, 12-31")) }

    actual open fun getLong(key: String, defaultValue: Long): Long {
        return prefs?.getLong(key, defaultValue) ?: defaultValue
    }

    actual open fun putLong(key: String, value: Long) {
        prefs?.putLong(key, value)
        try {
            prefs?.flush()
        } catch (_: Exception) {}
    }

    actual open fun getString(key: String, defaultValue: String): String {
        return prefs?.get(key, defaultValue) ?: defaultValue
    }

    actual open fun putString(key: String, value: String) {
        prefs?.put(key, value)
        if (key == "half_day_dates") {
            _halfDayDatesFlow.value = value
        }
        try {
            prefs?.flush()
        } catch (_: Exception) {}
    }

    actual open fun halfDayDatesFlow(): Flow<String> = _halfDayDatesFlow
}
