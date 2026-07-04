package de.wobilix.mytimetagging

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.NativeSqliteDriver
import de.wobilix.mytimetagging.db.TimeTaggingDatabase

actual class DriverFactory {
    actual fun createDriver(): SqlDriver {
        return NativeSqliteDriver(TimeTaggingDatabase.Schema, "mytimetagging.db")
    }
}
