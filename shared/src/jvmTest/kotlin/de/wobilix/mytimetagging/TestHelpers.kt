package de.wobilix.mytimetagging

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import de.wobilix.mytimetagging.db.TimeTaggingDatabase

/**
 * Creates a DatabaseHelper backed by an in-memory SQLite database for testing.
 */
fun createTestDatabaseHelper(): DatabaseHelper {
    val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
    TimeTaggingDatabase.Schema.create(driver)
    return DatabaseHelper.fromDriver(driver)
}

/**
 * A mock Settings implementation for testing that stores values in memory.
 */
class MockSettings : Settings() {
    private val longs = mutableMapOf<String, Long>()
    private val strings = mutableMapOf<String, String>()

    override fun getLong(key: String, defaultValue: Long): Long = longs[key] ?: defaultValue
    override fun putLong(key: String, value: Long) { longs[key] = value }
    override fun getString(key: String, defaultValue: String): String = strings[key] ?: defaultValue
    override fun putString(key: String, value: String) { strings[key] = value }
}

/**
 * Creates a test Settings instance that is isolated from the real system settings.
 */
fun createTestSettings(): Settings = MockSettings()
