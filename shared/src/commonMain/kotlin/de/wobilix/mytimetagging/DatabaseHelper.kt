package de.wobilix.mytimetagging

import de.wobilix.mytimetagging.db.TimeEntry
import de.wobilix.mytimetagging.db.TimeTaggingDatabase

class DatabaseHelper(driverFactory: DriverFactory) {
    private val database = TimeTaggingDatabase(driverFactory.createDriver())
    private val queries = database.timeEntryQueries

    fun insertEntry(buttonId: String, timestamp: Long) {
        queries.insert(buttonId, timestamp)
    }

    fun getAllEntries(): List<TimeEntry> {
        return queries.selectAll().executeAsList()
    }

    fun getEntriesInRange(start: Long, end: Long): List<TimeEntry> {
        return queries.selectByTimestampRange(start, end).executeAsList()
    }

    fun getLastEntry(): TimeEntry? {
        return queries.selectLast().executeAsOneOrNull()
    }

    fun hasOnclToday(startOfDayMillis: Long): Boolean {
        return queries.countOnclSince(startOfDayMillis).executeAsOne() > 0
    }

    fun hasOnclInRange(start: Long, end: Long): Boolean {
        return queries.countOnclInRange(start, end).executeAsOne() > 0
    }

    fun deleteEntry(id: Long) {
        queries.deleteById(id)
    }

    fun updateEntry(id: Long, buttonId: String, timestamp: Long) {
        queries.updateById(buttonId, timestamp, id)
    }
}
