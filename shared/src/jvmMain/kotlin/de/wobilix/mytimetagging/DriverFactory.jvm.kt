package de.wobilix.mytimetagging

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import de.wobilix.mytimetagging.db.TimeTaggingDatabase
import java.io.File

actual class DriverFactory {
    actual fun createDriver(): SqlDriver {
        val appDir = File(System.getProperty("user.home"), ".mytimetagging")
        appDir.mkdirs()
        val dbFile = File(appDir, "mytimetagging.db")
        val driver = JdbcSqliteDriver("jdbc:sqlite:${dbFile.absolutePath}")
        
        val schema = TimeTaggingDatabase.Schema
        val currentVersion = try {
            driver.executeQuery(null, "PRAGMA user_version;", { cursor ->
                val version = if (cursor.next().value) cursor.getLong(0) else 0L
                QueryResult.Value(version)
            }, 0).value ?: 0L
        } catch (e: Exception) {
            0L
        }

        if (currentVersion == 0L) {
            // Check if table already exists to avoid SQLITE_ERROR
            val tableExists = driver.executeQuery(null, "SELECT name FROM sqlite_master WHERE type='table' AND name='TimeEntry';", { cursor ->
                QueryResult.Value(cursor.next().value)
            }, 0).value ?: false

            if (!tableExists) {
                schema.create(driver)
            } else {
                // Existing DB without version tracking — treat as version 1 and migrate
                schema.migrate(driver, 1, schema.version)
            }
            driver.execute(null, "PRAGMA user_version = ${schema.version};", 0)
        } else if (currentVersion < schema.version) {
            schema.migrate(driver, currentVersion, schema.version)
            driver.execute(null, "PRAGMA user_version = ${schema.version};", 0)
        }
        return driver
    }
}
