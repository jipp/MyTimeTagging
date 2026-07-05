package de.wobilix.mytimetagging

import de.wobilix.mytimetagging.db.TimeEntry
import de.wobilix.mytimetagging.db.TimeTaggingDatabase
import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlin.text.RegexOption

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

    fun observeDistinctYears(): Flow<List<Long>> {
        return queries.selectDistinctYears()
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

    suspend fun importJson(json: String, contextYear: Int? = null, contextMonth: Int? = null): Int {
        val entryRegex = Regex("""\{"action"\s*:\s*"([^"]+)"\s*,\s*"timestamp"\s*:\s*"([^"]+)"\}""", RegexOption.IGNORE_CASE)
        val toImport = entryRegex.findAll(json).mapNotNull { match ->
            val rawAction = match.groupValues[1]
            val action = normalizeAction(rawAction)
            val ts = parseTimestamp(match.groupValues[2], contextYear, contextMonth)
            ts?.let { action to (it / 1000) * 1000 }
        }.distinct().toList()

        if (toImport.isEmpty()) return 0

        val minTs = toImport.minOf { it.second }
        val maxTs = toImport.maxOf { it.second }

        val existingSet = getEntriesInRange(minTs, maxTs).mapTo(mutableSetOf()) {
            it.button_id to (it.timestamp / 1000) * 1000
        }

        val toInsert = toImport.filter { it !in existingSet }
        if (toInsert.isNotEmpty()) {
            bulkInsert(toInsert)
        }
        return toInsert.size
    }

    // Blocking variants for shortcut/intent handlers that run outside coroutine scope
    fun insertEntryBlocking(buttonId: String, timestamp: Long) {
        queries.insert(buttonId, timestamp)
    }

    fun getEntriesInRangeBlocking(start: Long, end: Long): List<TimeEntry> {
        return queries.selectByTimestampRange(start, end).executeAsList()
    }

    private fun normalizeAction(raw: String): String {
        return when (raw.lowercase()) {
            "check-in", "checkin" -> Action.CHECK_IN
            "check-out", "checkout" -> Action.CHECK_OUT
            "oncl", "on-call" -> Action.ONCL
            "ill", "sick" -> Action.ILL
            "vac", "vacation" -> Action.VAC
            else -> raw
        }
    }
}
