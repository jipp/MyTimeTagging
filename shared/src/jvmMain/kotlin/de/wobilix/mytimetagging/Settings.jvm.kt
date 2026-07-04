package de.wobilix.mytimetagging

import java.util.prefs.Preferences

actual open class Settings {
    private val prefs = Preferences.userNodeForPackage(Settings::class.java)

    actual open fun getLong(key: String, defaultValue: Long): Long {
        return prefs.getLong(key, defaultValue)
    }

    actual open fun putLong(key: String, value: Long) {
        prefs.putLong(key, value)
        try {
            prefs.flush()
        } catch (_: Exception) {}
    }

    actual open fun getString(key: String, defaultValue: String): String {
        return prefs.get(key, defaultValue)
    }

    actual open fun putString(key: String, value: String) {
        prefs.put(key, value)
        try {
            prefs.flush()
        } catch (_: Exception) {}
    }
}
