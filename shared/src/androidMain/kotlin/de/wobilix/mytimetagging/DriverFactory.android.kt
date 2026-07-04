package de.wobilix.mytimetagging

import android.content.Context
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import de.wobilix.mytimetagging.db.TimeTaggingDatabase

actual class DriverFactory(private val context: Context) {
    actual fun createDriver(): SqlDriver {
        return AndroidSqliteDriver(TimeTaggingDatabase.Schema, context, "mytimetagging.db")
    }
}
