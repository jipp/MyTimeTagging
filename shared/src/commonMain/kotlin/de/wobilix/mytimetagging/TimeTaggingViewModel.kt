package de.wobilix.mytimetagging

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.wobilix.mytimetagging.db.TimeEntry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlin.text.RegexOption

@OptIn(ExperimentalCoroutinesApi::class)
class TimeTaggingViewModel(
    private val databaseHelper: DatabaseHelper,
    private val settings: Settings,
) : ViewModel() {

    private val _startDateMillis = MutableStateFlow(
        settings.getLong("start_date_millis", defaultStartDateMillis()).let {
            val minBound = parseDateToMillis("2000-01-01") ?: 0L
            if (it < minBound) defaultStartDateMillis() else it
        }
    )
    val startDateMillis: StateFlow<Long> = _startDateMillis.asStateFlow()

    private val _endDateMillis = MutableStateFlow(
        settings.getLong("end_date_millis", defaultEndDateMillis()).let {
            val maxBound = parseDateToMillis("2100-01-01") ?: Long.MAX_VALUE
            if (it > maxBound) defaultEndDateMillis() else it
        }
    )
    val endDateMillis: StateFlow<Long> = _endDateMillis.asStateFlow()

    private val _entries = MutableStateFlow<List<TimeEntry>>(emptyList())
    val entries: StateFlow<List<TimeEntry>> = _entries.asStateFlow()

    private val _sessions = MutableStateFlow<List<TimeSession>>(emptyList())
    val sessions: StateFlow<List<TimeSession>> = _sessions.asStateFlow()

    private val _weekGroups = MutableStateFlow<List<WeekGroup>>(emptyList())
    val weekGroups: StateFlow<List<WeekGroup>> = _weekGroups.asStateFlow()

    private val _lastAction = MutableStateFlow<String?>(null)
    val lastAction: StateFlow<String?> = _lastAction.asStateFlow()

    private val _lastCheckAction = MutableStateFlow<String?>(null)
    val lastCheckAction: StateFlow<String?> = _lastCheckAction.asStateFlow()

    private val _onclUsedToday = MutableStateFlow(value = false)
    val onclUsedToday: StateFlow<Boolean> = _onclUsedToday.asStateFlow()

    private val _illUsedToday = MutableStateFlow(value = false)
    val illUsedToday: StateFlow<Boolean> = _illUsedToday.asStateFlow()

    private val _vacationUsedToday = MutableStateFlow(value = false)
    val vacationUsedToday: StateFlow<Boolean> = _vacationUsedToday.asStateFlow()

    private val _onclCount = MutableStateFlow(0)
    val onclCount: StateFlow<Int> = _onclCount.asStateFlow()

    private val _illCount = MutableStateFlow(0)
    val illCount: StateFlow<Int> = _illCount.asStateFlow()

    private val _vacationCount = MutableStateFlow(0)
    val vacationCount: StateFlow<Int> = _vacationCount.asStateFlow()

    private val _showAddDialogRequested = MutableStateFlow(false)
    val showAddDialogRequested: StateFlow<Boolean> = _showAddDialogRequested.asStateFlow()

    fun requestAddDialog() {
        _showAddDialogRequested.value = true
    }

    fun consumeAddDialogRequest() {
        _showAddDialogRequested.value = false
    }

    private val _showExpandedWeeks = MutableStateFlow(
        parseExpandedWeeks(settings.getString("show_expanded_weeks", ""))
    )
    val showExpandedWeeks: StateFlow<Map<String, Boolean>> = _showExpandedWeeks.asStateFlow()

    private val _editExpandedWeeks = MutableStateFlow(
        parseExpandedWeeks(settings.getString("edit_expanded_weeks", ""))
    )
    val editExpandedWeeks: StateFlow<Map<String, Boolean>> = _editExpandedWeeks.asStateFlow()

    init {
        observeDatabase()
    }

    private fun observeDatabase() {
        viewModelScope.launch {
            combine(startDateMillis, endDateMillis) { start, end -> start to end }
                .flatMapLatest { (start, end) ->
                    databaseHelper.observeEntriesInRange(start, end)
                }.collect { result ->
                    updateEntriesState(result)
                }
        }

        viewModelScope.launch {
            // Also observe today's entries for status flags
            val todayStart = startOfTodayMillis()
            val todayEnd = todayStart + 24 * 60 * 60 * 1000L - 1
            databaseHelper.observeEntriesInRange(todayStart, todayEnd)
                .collect { todayEntries ->
                    _onclUsedToday.value = todayEntries.any { it.button_id == Action.ONCL }
                    _illUsedToday.value = todayEntries.any { it.button_id == Action.ILL }
                    _vacationUsedToday.value = todayEntries.any { it.button_id == Action.VAC }
                }
        }
    }

    suspend fun importEntries(json: String, fileName: String = ""): Int {
        try {
            // Try to extract year and month from filename
            val fileNameRegex = Regex("""(\d{4})(\d{2})""")
            val fileNameMatch = fileNameRegex.find(fileName)
            val contextYear = fileNameMatch?.groupValues?.get(1)?.toInt()
            val contextMonth = fileNameMatch?.groupValues?.get(2)?.toInt()

            val objectRegex = Regex("""\{[\s\S]+?\}""")
            val actionRegex = Regex(""""action"\s*:\s*"([^"]+)"""", RegexOption.IGNORE_CASE)
            // Look for both "timestamp":123456 and "timestamp":"..."
            val timestampRegex = Regex(""""timestamp"\s*:\s*(?:"([^"]*)"|([^",\s}]+))""", RegexOption.IGNORE_CASE)

            val rawToImport = mutableListOf<Pair<String, Long>>()
            objectRegex.findAll(json).forEach { match ->
                val objContent = match.value
                val action = actionRegex.find(objContent)?.groupValues?.get(1)
                val tsMatch = timestampRegex.find(objContent)
                val timestampStr = tsMatch?.groupValues?.get(1)?.takeIf { it.isNotEmpty() } 
                    ?: tsMatch?.groupValues?.get(2)

                if (action != null && timestampStr != null) {
                    val ts = timestampStr.toLongOrNull() ?: parseTimestamp(timestampStr, contextYear, contextMonth)
                    ts?.let {
                        // Truncate to second for unified comparison
                        val truncatedTs = (it / 1000) * 1000
                        rawToImport.add(action.lowercase() to truncatedTs)
                    }
                }
            }
            
            if (rawToImport.isNotEmpty()) {
                val distinctToImport = rawToImport.distinct()

                val minTs = distinctToImport.minOf { it.second }
                val maxTs = distinctToImport.maxOf { it.second }
                
                // Fetch existing and normalize them for comparison
                val existingEntries = databaseHelper.getEntriesInRange(minTs, maxTs)
                val existingSet = existingEntries.mapTo(mutableSetOf()) { 
                    it.button_id.lowercase() to (it.timestamp / 1000) * 1000 
                }

                val toInsert = distinctToImport.filter { it !in existingSet }

                if (toInsert.isNotEmpty()) {
                    databaseHelper.bulkInsert(toInsert)
                }
                return toInsert.size
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return 0
    }

    fun setStartDate(millis: Long) {
        _startDateMillis.value = millis
        settings.putLong("start_date_millis", millis)
    }

    fun setEndDate(millis: Long) {
        // Adjust to end of day (23:59:59) to ensure all entries of that day are included
        val endOfDay = combineDateAndTime(millis, 23, 59) + 59999
        _endDateMillis.value = endOfDay
        settings.putLong("end_date_millis", endOfDay)
    }

    fun insertEntry(action: String, timestamp: Long = currentTimeMillis()) {
        viewModelScope.launch {
            val normalizedAction = when (action.lowercase()) {
                "oncl" -> Action.ONCL
                "ill" -> Action.ILL
                "vac", "vacation" -> Action.VAC
                "check-in" -> Action.CHECK_IN
                "check-out" -> Action.CHECK_OUT
                else -> action
            }
            // Truncate to second to maintain unified timestamp precision
            val truncatedTs = (timestamp / 1000) * 1000
            databaseHelper.insertEntry(normalizedAction, truncatedTs)
        }
    }

    fun deleteEntry(id: Long) {
        viewModelScope.launch {
            databaseHelper.deleteEntry(id)
        }
    }

    fun updateEntry(id: Long, action: String, timestamp: Long) {
        viewModelScope.launch {
            val normalizedAction = when (action.lowercase()) {
                "oncl" -> Action.ONCL
                "ill" -> Action.ILL
                "vac", "vacation" -> Action.VAC
                "check-in" -> Action.CHECK_IN
                "check-out" -> Action.CHECK_OUT
                else -> action
            }
            // Truncate to second
            val truncatedTs = (timestamp / 1000) * 1000
            databaseHelper.updateEntry(id, normalizedAction, truncatedTs)
        }
    }

    fun getEntriesForExport(): List<TimeEntry> = _entries.value

    private fun updateEntriesState(result: List<TimeEntry>) {
        _entries.value = result
        _lastAction.value = result.firstOrNull()?.button_id
        _lastCheckAction.value = result.firstOrNull { it.button_id == Action.CHECK_IN || it.button_id == Action.CHECK_OUT }?.button_id

        // Group into sessions
        val sorted = result.sortedBy { it.timestamp }
        val sessionList = mutableListOf<TimeSession>()
        var lastCheckIn: TimeEntry? = null

        for (entry in sorted) {
            if (entry.button_id == Action.ONCL || entry.button_id == Action.ILL || entry.button_id == Action.VAC) {
                sessionList.add(TimeSession(singleEntry = entry))
                continue
            }
            val action = entry.button_id.lowercase()
            when {
                action.contains("in") -> {
                    if (lastCheckIn != null) sessionList.add(TimeSession(checkIn = lastCheckIn))
                    lastCheckIn = entry
                }
                action.contains("out") -> {
                    sessionList.add(TimeSession(checkIn = lastCheckIn, checkOut = entry))
                    lastCheckIn = null
                }
                else -> {
                    if (lastCheckIn != null) {
                        sessionList.add(TimeSession(checkIn = lastCheckIn))
                        lastCheckIn = null
                    }
                    sessionList.add(TimeSession(singleEntry = entry))
                }
            }
        }
        if (lastCheckIn != null) sessionList.add(TimeSession(checkIn = lastCheckIn))
        _sessions.value = sessionList

        // Update counts for the range
        _onclCount.value = result.count { it.button_id == Action.ONCL }
        _illCount.value = result.count { it.button_id == Action.ILL }
        _vacationCount.value = result.count { it.button_id == Action.VAC }

        // Group into weeks
        _weekGroups.value = sessionList.asSequence()
            .groupBy { Pair(getYear(it.timestamp), getWeekOfYear(it.timestamp)) }
            .map { (key, groupSessions) ->
                WeekGroup(key.first, key.second, groupSessions.sortedByDescending { it.timestamp })
            }
            .sortedByDescending { it.year * 100 + it.week }
            .toList()
    }

    fun refreshEntries() {
        // This can be used for manual refresh if needed (e.g. external changes)
        viewModelScope.launch {
            val start = _startDateMillis.value
            val end = _endDateMillis.value
            updateEntriesState(databaseHelper.getEntriesInRange(start, end))
        }
    }

    private fun parseExpandedWeeks(saved: String): Map<String, Boolean> {
        if (saved.isEmpty()) return emptyMap()
        return try {
            saved.split(",").associate {
                val parts = it.split(":")
                parts[0] to parts[1].toBoolean()
            }
        } catch (e: Exception) {
            emptyMap()
        }
    }

    fun toggleShowWeekExpansion(year: Int, week: Int) {
        val key = "$year-$week"
        val isExpanded = _showExpandedWeeks.value[key] ?: (isFirstWeek(year, week))
        val newMap = _showExpandedWeeks.value.toMutableMap()
        newMap[key] = !isExpanded
        _showExpandedWeeks.value = newMap
        settings.putString("show_expanded_weeks", newMap.entries.joinToString(",") { "${it.key}:${it.value}" })
    }

    fun toggleEditWeekExpansion(year: Int, week: Int) {
        val key = "$year-$week"
        val isExpanded = _editExpandedWeeks.value[key] ?: (isFirstWeek(year, week))
        val newMap = _editExpandedWeeks.value.toMutableMap()
        newMap[key] = !isExpanded
        _editExpandedWeeks.value = newMap
        settings.putString("edit_expanded_weeks", newMap.entries.joinToString(",") { "${it.key}:${it.value}" })
    }

    private fun isFirstWeek(year: Int, week: Int): Boolean {
        val lastWeek = _weekGroups.value.firstOrNull()
        return lastWeek != null && lastWeek.year == year && lastWeek.week == week
    }
}
