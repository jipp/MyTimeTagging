package de.wobilix.mytimetagging

import android.content.Context
import androidx.core.content.edit

actual class Settings(context: Context) {
    private val prefs = context.getSharedPreferences("mytimetagging_prefs", Context.MODE_PRIVATE)

    actual fun getLong(key: String, defaultValue: Long): Long {
        return prefs.getLong(key, defaultValue)
    }

    actual fun putLong(key: String, value: Long) {
        prefs.edit {putLong(key, value)}
    }

    actual fun getString(key: String, defaultValue: String): String {
        return prefs.getString(key, defaultValue) ?: defaultValue
    }

    actual fun putString(key: String, value: String) {
        prefs.edit { putString(key, value) }
    }
}
