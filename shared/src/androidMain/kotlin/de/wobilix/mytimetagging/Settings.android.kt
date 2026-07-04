package de.wobilix.mytimetagging

import android.content.Context
import androidx.core.content.edit

actual open class Settings(context: Context) {
    private val prefs = context.getSharedPreferences("mytimetagging_prefs", Context.MODE_PRIVATE)

    actual open fun getLong(key: String, defaultValue: Long): Long {
        return prefs.getLong(key, defaultValue)
    }

    actual open fun putLong(key: String, value: Long) {
        prefs.edit {putLong(key, value)}
    }

    actual open fun getString(key: String, defaultValue: String): String {
        return prefs.getString(key, defaultValue) ?: defaultValue
    }

    actual open fun putString(key: String, value: String) {
        prefs.edit { putString(key, value) }
    }
}
