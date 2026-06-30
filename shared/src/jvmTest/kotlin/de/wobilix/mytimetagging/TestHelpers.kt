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
 * Creates a test Settings instance. Uses real java.util.prefs but isolated per test
 * by the fact that tests run in the same JVM process with the same node.
 * For true isolation, clear keys after each test.
 */
fun createTestSettings(): Settings = Settings()
