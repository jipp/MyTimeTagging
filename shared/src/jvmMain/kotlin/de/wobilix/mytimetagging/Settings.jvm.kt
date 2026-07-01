package de.wobilix.mytimetagging

import java.util.prefs.Preferences

actual class Settings {
    private val prefs = Preferences.userNodeForPackage(Settings::class.java)

    actual fun getLong(key: String, defaultValue: Long): Long {
        return prefs.getLong(key, defaultValue)
    }

    actual fun putLong(key: String, value: Long) {
        prefs.putLong(key, value)
        prefs.flush()
    }

}
