package de.wobilix.mytimetagging

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.wobilix.mytimetagging.db.TimeEntry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class TimeTaggingViewModel(
    private val databaseHelper: DatabaseHelper,
    private val settings: Settings,
) : ViewModel() {

    private val _startDateMillis = MutableStateFlow(
        settings.getLong("start_date_millis", startOfMonthMillis())
    )
    val startDateMillis: StateFlow<Long> = _startDateMillis.asStateFlow()

    private val _endDateMillis = MutableStateFlow(
        settings.getLong("end_date_millis", endOfMonthMillis())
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

    init {
        refreshEntries()
        refreshOnclStatus()
    }

    fun requestAddDialog() {
        _showAddDialogRequested.value = true
    }

    fun consumeAddDialogRequest() {
        _showAddDialogRequested.value = false
    }

    fun importEntries(json: String, fileName: String = "") {
        viewModelScope.launch {
            try {
                // Try to extract year and month from filename
                val fileNameRegex = Regex("""(\d{4})(\d{2})""")
                val fileNameMatch = fileNameRegex.find(fileName)
                val contextYear = fileNameMatch?.groupValues?.get(1)?.toInt()
                val contextMonth = fileNameMatch?.groupValues?.get(2)?.toInt()

                // Find all { ... } blocks
                val objectRegex = Regex("""\{[^{}]+\}""")
                val actionRegex = Regex(""""action"\s*:\s*"([^"]+)"""")
                val timestampRegex = Regex(""""timestamp"\s*:\s*"([^"]+)"""")

                val rawToImport = mutableListOf<Pair<String, Long>>()
                objectRegex.findAll(json).forEach { match ->
                    val objContent = match.value
                    val action = actionRegex.find(objContent)?.groupValues?.get(1)
                    val timestampStr = timestampRegex.find(objContent)?.groupValues?.get(1)

                    if (action != null && timestampStr != null) {
                        parseTimestamp(timestampStr, contextYear, contextMonth)?.let {
                            rawToImport.add(action to it)
                        }
                    }
                }
                
                if (rawToImport.isNotEmpty()) {
                    // Remove duplicates within the imported file itself
                    val distinctToImport = rawToImport.distinct()

                    // Find range to fetch only necessary existing entries
                    val minTs = distinctToImport.minOf { it.second }
                    val maxTs = distinctToImport.maxOf { it.second }
                    val existingEntries = databaseHelper.getEntriesInRange(minTs, maxTs)
                    val existingSet = existingEntries.mapTo(mutableSetOf()) { it.button_id to it.timestamp }

                    val toInsert = distinctToImport.filter { it !in existingSet }

                    if (toInsert.isNotEmpty()) {
                        databaseHelper.bulkInsert(toInsert)
                        refreshEntries()
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun setStartDate(millis: Long) {
        _startDateMillis.value = millis
        settings.putLong("start_date_millis", millis)
        refreshEntries()
    }

    fun setEndDate(millis: Long) {
        // Adjust to end of day (23:59:59) to ensure all entries of that day are included
        val endOfDay = combineDateAndTime(millis, 23, 59) + 59999
        _endDateMillis.value = endOfDay
        settings.putLong("end_date_millis", endOfDay)
        refreshEntries()
    }

    fun insertEntry(action: String, timestamp: Long = currentTimeMillis()) {
        viewModelScope.launch {
            databaseHelper.insertEntry(action, timestamp)
            refreshEntries()
            if (action == Action.ONCL) {
                _onclUsedToday.value = true
            }
            if (action == Action.ILL) {
                _illUsedToday.value = true
            }
            if (action == Action.VACATION) {
                _vacationUsedToday.value = true
            }
        }
    }

    fun deleteEntry(id: Long) {
        viewModelScope.launch {
            databaseHelper.deleteEntry(id)
            refreshEntries()
            refreshOnclStatus()
        }
    }

    fun updateEntry(id: Long, action: String, timestamp: Long) {
        viewModelScope.launch {
            databaseHelper.updateEntry(id, action, timestamp)
            refreshEntries()
            refreshOnclStatus()
        }
    }

    fun getEntriesForExport(): List<TimeEntry> = _entries.value

    fun refreshEntries() {
        viewModelScope.launch {
            val start = _startDateMillis.value
            val end = _endDateMillis.value
            val result = databaseHelper.getEntriesInRange(start, end)
            _entries.value = result
            _lastAction.value = result.firstOrNull()?.button_id
            _lastCheckAction.value = result.firstOrNull { it.button_id == Action.CHECK_IN || it.button_id == Action.CHECK_OUT }?.button_id

            // Group into sessions
            val sorted = result.sortedBy { it.timestamp }
            val sessionList = mutableListOf<TimeSession>()
            var lastCheckIn: TimeEntry? = null

            for (entry in sorted) {
                if (entry.button_id == Action.ONCL || entry.button_id == Action.ILL || entry.button_id == Action.VACATION) {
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
            _vacationCount.value = result.count { it.button_id == Action.VACATION }

            // Group into weeks
            _weekGroups.value = sessionList
                .groupBy { Pair(getYear(it.timestamp), getWeekOfYear(it.timestamp)) }
                .map { (key, groupSessions) ->
                    WeekGroup(key.first, key.second, groupSessions.sortedByDescending { it.timestamp })
                }
                .sortedByDescending { it.year * 100 + it.week }
        }
    }

    private fun refreshOnclStatus() {
        viewModelScope.launch {
            val todayStart = startOfTodayMillis()
            val todayEnd = todayStart + 24 * 60 * 60 * 1000L - 1
            val todayEntries = databaseHelper.getEntriesInRange(todayStart, todayEnd)
            _onclUsedToday.value = todayEntries.any { it.button_id == Action.ONCL }
            _illUsedToday.value = todayEntries.any { it.button_id == Action.ILL }
            _vacationUsedToday.value = todayEntries.any { it.button_id == Action.VACATION }
        }
    }
}
