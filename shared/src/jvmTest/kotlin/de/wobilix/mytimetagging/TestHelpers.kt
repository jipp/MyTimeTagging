package de.wobilix.mytimetagging

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import de.wobilix.mytimetagging.db.TimeTaggingDatabase

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Creates a DatabaseHelper backed by an in-memory SQLite database for testing.
 */
fun createTestDatabaseHelper(dispatcher: kotlinx.coroutines.CoroutineDispatcher? = null): DatabaseHelper {
    val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
    TimeTaggingDatabase.Schema.create(driver)
    return if (dispatcher != null) {
        DatabaseHelper(driver, dispatcher)
    } else {
        DatabaseHelper.fromDriver(driver)
    }
}

/**
 * A mock Settings implementation for testing that stores values in memory.
 */
class MockSettings : Settings() {
    private val longs = mutableMapOf<String, Long>()
    private val strings = mutableMapOf<String, String>()
    private val _halfDayDatesFlow = MutableStateFlow("12-24, 12-31")

    override fun getLong(key: String, defaultValue: Long): Long = longs[key] ?: defaultValue
    override fun putLong(key: String, value: Long) { longs[key] = value }
    override fun getString(key: String, defaultValue: String): String = strings[key] ?: defaultValue
    override fun putString(key: String, value: String) { 
        strings[key] = value 
        if (key == "half_day_dates") {
            _halfDayDatesFlow.value = value
        }
    }
    override fun halfDayDatesFlow(): Flow<String> = _halfDayDatesFlow
}

/**
 * Creates a test Settings instance that is isolated from the real system settings.
 */
fun createTestSettings(): Settings = MockSettings()
