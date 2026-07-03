package de.wobilix.mytimetagging

import de.wobilix.mytimetagging.db.TimeEntry
import de.wobilix.mytimetagging.db.TimeTaggingDatabase
import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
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

    fun observeEntriesInRange(start: Long, end: Long): Flow<List<TimeEntry>> {
        return queries.selectByTimestampRange(start, end)
            .asFlow()
            .mapToList(Dispatchers.IO)
    }

    suspend fun getLastEntry(): TimeEntry? = withContext(Dispatchers.IO) {
        queries.selectLast().executeAsOneOrNull()
    }

    suspend fun deleteEntry(id: Long) = withContext(Dispatchers.IO) {
        queries.deleteById(id)
    }

    suspend fun updateEntry(id: Long, buttonId: String, timestamp: Long) = withContext(Dispatchers.IO) {
        queries.updateById(buttonId, timestamp, id)
    }

    suspend fun bulkInsert(entries: List<Pair<String, Long>>) = withContext(Dispatchers.IO) {
        queries.transaction {
            entries.forEach { (action, timestamp) ->
                queries.insert(action, timestamp)
            }
        }
    }

    // Blocking variants for shortcut/intent handlers that run outside coroutine scope
    fun insertEntryBlocking(buttonId: String, timestamp: Long) {
        queries.insert(buttonId, timestamp)
    }

    fun getEntriesInRangeBlocking(start: Long, end: Long): List<TimeEntry> {
        return queries.selectByTimestampRange(start, end).executeAsList()
    }
}
