package de.wobilix.mytimetagging

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import de.wobilix.mytimetagging.db.TimeTaggingDatabase
import java.io.File

actual class DriverFactory {
    actual fun createDriver(): SqlDriver {
        val appDir = File(System.getProperty("user.home"), ".mytimetagging")
        appDir.mkdirs()
        val dbFile = File(appDir, "mytimetagging.db")
        val dbExists = dbFile.exists()
        val driver = JdbcSqliteDriver("jdbc:sqlite:${dbFile.absolutePath}")
        if (!dbExists) {
            TimeTaggingDatabase.Schema.create(driver)
        }
        return driver
    }
}
