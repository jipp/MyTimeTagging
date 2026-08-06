package de.wobilix.mytimetagging

import kotlinx.coroutines.flow.Flow

expect open class Settings {
    open fun getLong(key: String, defaultValue: Long): Long
    open fun putLong(key: String, value: Long)
    open fun getString(key: String, defaultValue: String): String
    open fun putString(key: String, value: String)
    open fun halfDayDatesFlow(): Flow<String>
}
