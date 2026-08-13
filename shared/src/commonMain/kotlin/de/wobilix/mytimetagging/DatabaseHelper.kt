package de.wobilix.mytimetagging

import de.wobilix.mytimetagging.db.TimeEntry
import de.wobilix.mytimetagging.db.TimeTaggingDatabase
import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlin.text.RegexOption

class DatabaseHelper(
    private val database: TimeTaggingDatabase, 
    private val driver: app.cash.sqldelight.db.SqlDriver,
    private val dispatcher: kotlinx.coroutines.CoroutineDispatcher = Dispatchers.IO
) {
    private val queries get() = database.timeEntryQueries

    /** Secondary constructor for easy instantiation from Swift or DI. */
    constructor(driverFactory: DriverFactory) : this(driverFactory.createDriver())

    private constructor(driver: app.cash.sqldelight.db.SqlDriver) : this(TimeTaggingDatabase(driver), driver)

    constructor(driver: app.cash.sqldelight.db.SqlDriver, dispatcher: kotlinx.coroutines.CoroutineDispatcher) : 
        this(TimeTaggingDatabase(driver), driver, dispatcher)

    companion object {
        /** Creates a DatabaseHelper from a DriverFactory. */
        operator fun invoke(driverFactory: DriverFactory): DatabaseHelper {
            val driver = driverFactory.createDriver()
            return DatabaseHelper(TimeTaggingDatabase(driver), driver)
        }

        /** Creates a DatabaseHelper from a raw SqlDriver (for testing). */
        fun fromDriver(driver: app.cash.sqldelight.db.SqlDriver): DatabaseHelper {
            return DatabaseHelper(TimeTaggingDatabase(driver), driver)
        }

        // Pre-compiled regex patterns for import parsing (avoid recompilation per call)
        private val tsFirstRegex = Regex("""\{"timestamp"\s*:\s*"([^"]+)"\s*,\s*"action"\s*:\s*"([^"]+)"\}""", RegexOption.IGNORE_CASE)
        private val actionFirstRegex = Regex("""\{"action"\s*:\s*"([^"]+)"\s*,\s*"timestamp"\s*:\s*"([^"]+)"\}""", RegexOption.IGNORE_CASE)
    }

    fun close() {
        driver.close()
    }

    suspend fun insertEntry(buttonId: String, timestamp: Long) = withContext(dispatcher) {
        queries.insert(buttonId, timestamp)
    }

    suspend fun getAllEntries(): List<TimeEntry> = withContext(dispatcher) {
        queries.selectAll().executeAsList()
    }

    suspend fun getEntriesInRange(start: Long, end: Long): List<TimeEntry> = withContext(dispatcher) {
        queries.selectByTimestampRange(start, end).executeAsList()
    }

    fun observeEntriesInRange(start: Long, end: Long): Flow<List<TimeEntry>> {
        return queries.selectByTimestampRange(start, end)
            .asFlow()
            .mapToList(dispatcher)
    }

    fun observeLastEntry(): Flow<TimeEntry?> {
        return queries.selectLast()
            .asFlow()
            .mapToList(dispatcher)
            .map { it.firstOrNull() }
    }

    fun observeLastClockAction(): Flow<TimeEntry?> {
        return queries.selectLastClockAction()
            .asFlow()
            .map { it.executeAsOneOrNull() }
            .flowOn(dispatcher)
    }

    fun observeLastTravelAction(): Flow<TimeEntry?> {
        return queries.selectLastTravelAction()
            .asFlow()
            .map { it.executeAsOneOrNull() }
            .flowOn(dispatcher)
    }

    fun observeEntriesForToday(todayStart: Long, todayEnd: Long): Flow<List<TimeEntry>> {
        return queries.selectByTimestampRange(todayStart, todayEnd)
            .asFlow()
            .mapToList(dispatcher)
    }

    fun observeDistinctYears(): Flow<List<Long>> {
        return queries.selectDistinctYears()
            .asFlow()
            .mapToList(dispatcher)
    }

    suspend fun getLastEntry(): TimeEntry? = withContext(dispatcher) {
        queries.selectLast().executeAsOneOrNull()
    }

    suspend fun deleteEntry(id: Long) = withContext(dispatcher) {
        queries.deleteById(id)
    }

    suspend fun deleteEntriesInRange(start: Long, end: Long): Long = withContext(dispatcher) {
        val count = queries.countByTimestampRange(start, end).executeAsOne()
        queries.deleteByTimestampRange(start, end)
        count
    }

    suspend fun countEntriesInRange(start: Long, end: Long): Long = withContext(dispatcher) {
        queries.countByTimestampRange(start, end).executeAsOne()
    }

    suspend fun updateEntry(id: Long, buttonId: String, timestamp: Long) = withContext(dispatcher) {
        queries.updateById(buttonId, timestamp, id)
    }

    suspend fun bulkInsert(entries: List<Pair<String, Long>>) = withContext(dispatcher) {
        queries.transaction {
            entries.forEach { (action, timestamp) ->
                queries.insert(action, timestamp)
            }
        }
    }

    suspend fun importJson(json: String, contextYear: Int? = null, contextMonth: Int? = null): Int {
        val toImport = (tsFirstRegex.findAll(json).map { match ->
            val rawAction = match.groupValues[2]
            val action = Action.normalize(rawAction) ?: rawAction
            val ts = parseTimestamp(match.groupValues[1], contextYear, contextMonth)
            ts?.let {
                val finalTs = if (action in Action.specialActions) dayStartMillis(it) else (it / 1000) * 1000
                if ((action == Action.ILL || action == Action.VAC || action == Action.FLX) && !isWeekday(finalTs)) {
                    null
                } else {
                    action to finalTs
                }
            }
        } + actionFirstRegex.findAll(json).map { match ->
            val rawAction = match.groupValues[1]
            val action = Action.normalize(rawAction) ?: rawAction
            val ts = parseTimestamp(match.groupValues[2], contextYear, contextMonth)
            ts?.let {
                val finalTs = if (action in Action.specialActions) dayStartMillis(it) else (it / 1000) * 1000
                if ((action == Action.ILL || action == Action.VAC || action == Action.FLX) && !isWeekday(finalTs)) {
                    null
                } else {
                    action to finalTs
                }
            }
        }).filterNotNull().distinct().toList()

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

    suspend fun importCsv(csv: String, contextYear: Int? = null, contextMonth: Int? = null): Int {
        val lines = csv.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) return 0

        // Detect column order from header, default to timestamp;action (new format)
        val hasHeader = lines.first().lowercase().contains("action") && lines.first().lowercase().contains("timestamp")
        val headerLine = if (hasHeader) lines.first().lowercase() else ""
        val dataLines = if (hasHeader) lines.drop(1) else lines

        // Determine column indices from header
        val headerParts = headerLine.split(";").map { it.trim() }
        val timestampIdx: Int
        val actionIdx: Int
        if (headerParts.indexOf("action") >= 0 && headerParts.indexOf("timestamp") >= 0) {
            actionIdx = headerParts.indexOf("action")
            timestampIdx = headerParts.indexOf("timestamp")
        } else {
            // Default: timestamp first, action second
            timestampIdx = 0
            actionIdx = 1
        }

        val toImport = dataLines.mapNotNull { line ->
            val parts = line.split(";")
            if (parts.size >= 2) {
                val rawAction = parts[actionIdx].trim()
                val action = Action.normalize(rawAction) ?: rawAction
                val ts = parseTimestamp(parts[timestampIdx].trim(), contextYear, contextMonth)
                ts?.let {
                    val finalTs = if (action in Action.specialActions) dayStartMillis(it) else (it / 1000) * 1000
                    if ((action == Action.ILL || action == Action.VAC || action == Action.FLX) && !isWeekday(finalTs)) {
                        null
                    } else {
                        action to finalTs
                    }
                }
            } else {
                null
            }
        }.distinct()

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

    suspend fun importData(content: String, fileName: String = "", contextYear: Int? = null, contextMonth: Int? = null): Int {
        return if (fileName.endsWith(".csv", ignoreCase = true) || isCsvContent(content)) {
            importCsv(content, contextYear, contextMonth)
        } else {
            importJson(content, contextYear, contextMonth)
        }
    }

    private fun isCsvContent(content: String): Boolean {
        val firstLine = content.lines().firstOrNull { it.isNotBlank() } ?: return false
        // CSV starts with header "action;timestamp" or a data line with semicolons
        return firstLine.contains(";") && !firstLine.trimStart().startsWith("[") && !firstLine.trimStart().startsWith("{")
    }

    private fun performSmartInsert(action: String, timestamp: Long, force: Boolean) {
        val baseAction = Action.normalize(action) ?: action
        val normalizedAction = resolveToggleBlocking(baseAction)

        val lastClock = getLastClockActionBlocking()
        val lastTravel = getLastTravelActionBlocking()

        if (!force) {
            if (normalizedAction == Action.CLOCK_IN && lastClock?.button_id == Action.CLOCK_IN) {
                return
            }
            if (normalizedAction == Action.CLOCK_OUT && (lastClock == null || lastClock.button_id == Action.CLOCK_OUT)) {
                return
            }

            if (normalizedAction == Action.TRAV_IN && lastTravel?.button_id == Action.TRAV_IN) {
                return
            }
            if (normalizedAction == Action.TRAV_OUT && (lastTravel == null || lastTravel.button_id == Action.TRAV_OUT)) {
                return
            }
        }

        queries.transaction {
            if (normalizedAction == Action.CLOCK_OUT && lastClock?.button_id == Action.CLOCK_IN) {
                var currentSplitTs: Long = lastClock.timestamp
                if (timestamp > currentSplitTs) {
                    while (!isSameDayForSession(currentSplitTs, timestamp)) {
                        val nextMidnight = dayStartMillis(currentSplitTs) + 24 * 3600 * 1000L
                        queries.insert(Action.CLOCK_OUT, nextMidnight)
                        queries.insert(Action.CLOCK_IN, nextMidnight)
                        currentSplitTs = nextMidnight
                    }
                }
            }
            if (normalizedAction == Action.TRAV_OUT && lastTravel?.button_id == Action.TRAV_IN) {
                var currentSplitTs: Long = lastTravel.timestamp
                if (timestamp > currentSplitTs) {
                    while (!isSameDayForSession(currentSplitTs, timestamp)) {
                        val nextMidnight = dayStartMillis(currentSplitTs) + 24 * 3600 * 1000L
                        queries.insert(Action.TRAV_OUT, nextMidnight)
                        queries.insert(Action.TRAV_IN, nextMidnight)
                        currentSplitTs = nextMidnight
                    }
                }
            }

            if (normalizedAction == Action.ONCL) {
                val targetDayStart = dayStartMillis(timestamp)
                val targetDayEnd = targetDayStart + 24 * 60 * 60 * 1000L - 1
                val countToday = queries.selectTodayByAction(targetDayStart, targetDayEnd, normalizedAction).executeAsOne()
                if (countToday > 0) return@transaction
            }

            if (normalizedAction == Action.ILL || normalizedAction == Action.VAC || normalizedAction == Action.FLX) {
                if (!isWeekday(timestamp)) return@transaction
                val targetDayStart = dayStartMillis(timestamp)
                val targetDayEnd = targetDayStart + 24 * 60 * 60 * 1000L - 1
                val countToday = queries.countExclusiveActionsToday(targetDayStart, targetDayEnd).executeAsOne()
                if (countToday > 0) return@transaction
            }

            val finalTs = if (normalizedAction in Action.specialActions) {
                dayStartMillis(timestamp)
            } else {
                (timestamp / 1000) * 1000
            }

            // Guard: ensure clock-out is not before clock-in due to clock drift or manual edits
            val adjustedTs = when {
                normalizedAction == Action.CLOCK_OUT && lastClock?.button_id == Action.CLOCK_IN && finalTs < lastClock.timestamp -> lastClock.timestamp
                normalizedAction == Action.TRAV_OUT && lastTravel?.button_id == Action.TRAV_IN && finalTs < lastTravel.timestamp -> lastTravel.timestamp
                else -> finalTs
            }

            queries.insert(normalizedAction, adjustedTs)
        }
    }

    suspend fun smartInsert(action: String, timestamp: Long, force: Boolean = false) = withContext(dispatcher) {
        performSmartInsert(action, timestamp, force)
    }

    fun smartInsertBlocking(action: String, timestamp: Long, force: Boolean = false) {
        performSmartInsert(action, timestamp, force)
    }

    // Blocking variants for shortcut/intent handlers that run outside coroutine scope
    fun insertEntryBlocking(buttonId: String, timestamp: Long) {
        val normalized = Action.normalize(buttonId) ?: buttonId
        val truncatedTs = (timestamp / 1000) * 1000
        queries.insert(normalized, truncatedTs)
    }

    fun getEntriesInRangeBlocking(startTs: Long, endTs: Long): List<TimeEntry> {
        return queries.selectByTimestampRange(startTs, endTs).executeAsList()
    }

    fun getLastClockActionBlocking(): TimeEntry? {
        return queries.selectLastClockAction().executeAsOneOrNull()
    }

    fun getLastTravelActionBlocking(): TimeEntry? {
        return queries.selectLastTravelAction().executeAsOneOrNull()
    }

    fun resolveToggleBlocking(action: String): String {
        return performToggleResolution(action, { getLastClockActionBlocking() }, { getLastTravelActionBlocking() })
    }

    suspend fun resolveToggle(action: String): String = withContext(dispatcher) {
        performToggleResolution(action, 
            { queries.selectLastClockAction().executeAsOneOrNull() }, 
            { queries.selectLastTravelAction().executeAsOneOrNull() }
        )
    }

    private fun performToggleResolution(
        action: String,
        lastClock: () -> TimeEntry?,
        lastTravel: () -> TimeEntry?
    ): String {
        return when (action) {
            Action.CLOCK_TOGGLE -> {
                val last = lastClock()
                if (last?.button_id == Action.CLOCK_IN) Action.CLOCK_OUT else Action.CLOCK_IN
            }
            Action.TRAV_TOGGLE -> {
                val last = lastTravel()
                if (last?.button_id == Action.TRAV_IN) Action.TRAV_OUT else Action.TRAV_IN
            }
            else -> action
        }
    }

    fun countTodayByActionBlocking(todayStart: Long, todayEnd: Long, action: String): Long {
        return queries.selectTodayByAction(todayStart, todayEnd, action).executeAsOne()
    }

    fun countExclusiveActionsTodayBlocking(todayStart: Long, todayEnd: Long): Long {
        return queries.countExclusiveActionsToday(todayStart, todayEnd).executeAsOne()
    }
}
