package de.wobilix.mytimetagging

import android.content.Context

actual class Settings(context: Context) {
    private val prefs = context.getSharedPreferences("mytimetagging_prefs", Context.MODE_PRIVATE)

    actual fun getLong(key: String, defaultValue: Long): Long {
        return prefs.getLong(key, defaultValue)
    }

    actual fun putLong(key: String, value: Long) {
        prefs.edit().putLong(key, value).apply()
    }

    actual fun getInt(key: String, defaultValue: Int): Int {
        return prefs.getInt(key, defaultValue)
    }

    actual fun putInt(key: String, value: Int) {
        prefs.edit().putInt(key, value).apply()
    }
}
