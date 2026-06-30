package de.wobilix.mytimetagging

import de.wobilix.mytimetagging.db.TimeEntry
import de.wobilix.mytimetagging.db.TimeTaggingDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext

class DatabaseHelper private constructor(private val database: TimeTaggingDatabase) {
    private val queries get() = database.timeEntryQueries

    constructor(driverFactory: DriverFactory) : this(TimeTaggingDatabase(driverFactory.createDriver()))

    companion object {
        /** Creates a DatabaseHelper from a raw SqlDriver (for testing). */
        fun fromDriver(driver: app.cash.sqldelight.db.SqlDriver): DatabaseHelper {
            return DatabaseHelper(TimeTaggingDatabase(driver))
        }
    }

    suspend fun insertEntry(buttonId: String, timestamp: Long) = withContext(Dispatchers.IO) {
        queries.insert(buttonId, timestamp)
    }

    suspend fun getAllEntries(): List<TimeEntry> = withContext(Dispatchers.IO) {
        queries.selectAll().executeAsList()
    }

    suspend fun getEntriesInRange(start: Long, end: Long): List<TimeEntry> = withContext(Dispatchers.IO) {
        queries.selectByTimestampRange(start, end).executeAsList()
    }

    suspend fun getLastEntry(): TimeEntry? = withContext(Dispatchers.IO) {
        queries.selectLast().executeAsOneOrNull()
    }

    suspend fun hasOnclToday(startOfDayMillis: Long): Boolean = withContext(Dispatchers.IO) {
        queries.countOnclSince(startOfDayMillis).executeAsOne() > 0
    }

    suspend fun hasOnclInRange(start: Long, end: Long): Boolean = withContext(Dispatchers.IO) {
        queries.countOnclInRange(start, end).executeAsOne() > 0
    }

    suspend fun deleteEntry(id: Long) = withContext(Dispatchers.IO) {
        queries.deleteById(id)
    }

    suspend fun updateEntry(id: Long, buttonId: String, timestamp: Long) = withContext(Dispatchers.IO) {
        queries.updateById(buttonId, timestamp, id)
    }

    // Blocking variants for shortcut/intent handlers that run outside coroutine scope
    fun insertEntryBlocking(buttonId: String, timestamp: Long) {
        queries.insert(buttonId, timestamp)
    }

    fun hasOnclTodayBlocking(startOfDayMillis: Long): Boolean {
        return queries.countOnclSince(startOfDayMillis).executeAsOne() > 0
    }

    fun hasOnclInRangeBlocking(start: Long, end: Long): Boolean {
        return queries.countOnclInRange(start, end).executeAsOne() > 0
    }

    fun getEntriesInRangeBlocking(start: Long, end: Long): List<TimeEntry> {
        return queries.selectByTimestampRange(start, end).executeAsList()
    }
}
