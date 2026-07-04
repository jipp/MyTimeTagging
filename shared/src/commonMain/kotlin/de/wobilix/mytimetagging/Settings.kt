package de.wobilix.mytimetagging

expect open class Settings {
    open fun getLong(key: String, defaultValue: Long): Long
    open fun putLong(key: String, value: Long)
    open fun getString(key: String, defaultValue: String): String
    open fun putString(key: String, value: String)
}
