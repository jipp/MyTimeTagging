package de.wobilix.mytimetagging

expect class Settings {
    fun getLong(key: String, defaultValue: Long): Long
    fun putLong(key: String, value: Long)
}
