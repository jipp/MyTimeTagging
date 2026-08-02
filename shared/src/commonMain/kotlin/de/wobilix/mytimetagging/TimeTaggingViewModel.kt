package de.wobilix.mytimetagging

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.wobilix.mytimetagging.db.TimeEntry
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class TimeTaggingViewModel(
    private val databaseHelper: DatabaseHelper,
    private val settings: Settings,
) : ViewModel() {

    private val _entries = MutableStateFlow<List<TimeEntry>>(emptyList())
    val entries: StateFlow<List<TimeEntry>> = _entries.asStateFlow()

    private val _availableYears = MutableStateFlow<List<Int>>(emptyList())
    val availableYears: StateFlow<List<Int>> = _availableYears.asStateFlow()

    private val _selectedYear = MutableStateFlow<Int?>(getYear(currentTimeMillis()))
    val selectedYear: StateFlow<Int?> = _selectedYear.asStateFlow()

    private val _sessions = MutableStateFlow<List<TimeSession>>(emptyList())
    val sessions: StateFlow<List<TimeSession>> = _sessions.asStateFlow()

    private val _weekGroups = MutableStateFlow<List<WeekGroup>>(emptyList())
    val weekGroups: StateFlow<List<WeekGroup>> = _weekGroups.asStateFlow()

    private val _lastAction = MutableStateFlow<String?>(null)
    val lastAction: StateFlow<String?> = _lastAction.asStateFlow()

    private val _lastCheckAction = MutableStateFlow<String?>(null)
    val lastCheckAction: StateFlow<String?> = _lastCheckAction.asStateFlow()

    private val _lastCheckTimestamp = MutableStateFlow<Long?>(null)

    private val _lastTravelAction = MutableStateFlow<String?>(null)
    val lastTravelAction: StateFlow<String?> = _lastTravelAction.asStateFlow()

    private val _lastTravelTimestamp = MutableStateFlow<Long?>(null)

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

    private val _showAddDialogRequested = MutableStateFlow(value = false)
    val showAddDialogRequested: StateFlow<Boolean> = _showAddDialogRequested.asStateFlow()

    fun requestAddDialog() {
        _showAddDialogRequested.value = true
    }

    fun consumeAddDialogRequest() {
        _showAddDialogRequested.value = false
    }

    private val _showExpandedWeeks = MutableStateFlow(
        parseExpandedWeeks(settings.getString("show_expanded_weeks", "")),
    )
    val showExpandedWeeks: StateFlow<Map<String, Boolean>> = _showExpandedWeeks.asStateFlow()

    private val _editExpandedWeeks = MutableStateFlow(
        parseExpandedWeeks(settings.getString("edit_expanded_weeks", "")),
    )
    val editExpandedWeeks: StateFlow<Map<String, Boolean>> = _editExpandedWeeks.asStateFlow()

    init {
        observeDatabase()
    }

    private fun observeDatabase() {
        viewModelScope.launch {
            databaseHelper.observeDistinctYears().collect { years ->
                val intYears = years.map { it.toInt() }
                _availableYears.value = intYears
                if ((_selectedYear.value == null) && intYears.isNotEmpty()) {
                    _selectedYear.value = intYears.first()
                }
            }
        }

        viewModelScope.launch {
            selectedYear.flatMapLatest { year ->
                val start = if (year != null) {
                    parseDateToMillis("$year-01-01") ?: 0L
                } else 0L
                
                val end = if (year != null) {
                    (parseDateToMillis("$year-12-31")?.let { it + 24 * 3600 * 1000L }) ?: Long.MAX_VALUE
                } else Long.MAX_VALUE

                databaseHelper.observeEntriesInRange(start, end)
            }.collect { result ->
                updateEntriesState(result)
            }
        }

        // Observe last clock action (targeted query instead of full table scan)
        viewModelScope.launch {
            databaseHelper.observeLastClockAction().collect { entry ->
                _lastCheckAction.value = entry?.button_id
                _lastCheckTimestamp.value = entry?.timestamp
            }
        }

        // Observe last travel action
        viewModelScope.launch {
            databaseHelper.observeLastTravelAction().collect { entry ->
                _lastTravelAction.value = entry?.button_id
                _lastTravelTimestamp.value = entry?.timestamp
            }
        }

        // Observe today's entries for ONCL/ILL/VAC state and last action
        viewModelScope.launch {
            val todayStart = startOfTodayMillis()
            val todayEnd = todayStart + 24 * 60 * 60 * 1000L - 1
            databaseHelper.observeEntriesForToday(todayStart, todayEnd).collect { todayEntries ->
                _onclUsedToday.value = todayEntries.any { it.button_id == Action.ONCL }
                _illUsedToday.value = todayEntries.any { it.button_id == Action.ILL }
                _vacationUsedToday.value = todayEntries.any { it.button_id == Action.VAC }
            }
        }

        // Observe last action overall (single-row query, not full table scan)
        viewModelScope.launch {
            databaseHelper.observeLastEntry().collect { entry ->
                _lastAction.value = entry?.button_id
            }
        }
    }

    suspend fun importEntries(content: String, fileName: String = ""): Int {
        // Try to extract year and month from filename for context if needed
        val fileNameRegex = Regex("""(\d{4})(\d{2})""")
        val fileNameMatch = fileNameRegex.find(fileName)
        val contextYear = fileNameMatch?.groupValues?.get(1)?.toInt()
        val contextMonth = fileNameMatch?.groupValues?.get(2)?.toInt()

        return databaseHelper.importData(content, fileName, contextYear, contextMonth)
    }

    fun setSelectedYear(year: Int?) {
        _selectedYear.value = year
    }

    fun insertEntry(action: String, timestamp: Long = currentTimeMillis(), force: Boolean = false) {
        viewModelScope.launch {
            val normalizedAction = Action.normalize(action) ?: action
            
            // Check for valid state transitions for clock-in/out and travel-in/out
            val lastCheck = _lastCheckAction.value
            val lastCheckTs = _lastCheckTimestamp.value
            val lastTravel = _lastTravelAction.value
            val lastTravelTs = _lastTravelTimestamp.value

            if (!force) {
                if (normalizedAction == Action.CLOCK_IN && lastCheck == Action.CLOCK_IN) return@launch
                if (normalizedAction == Action.CLOCK_OUT && (lastCheck == null || lastCheck == Action.CLOCK_OUT)) return@launch

                if (normalizedAction == Action.TRAV_IN && lastTravel == Action.TRAV_IN) return@launch
                if (normalizedAction == Action.TRAV_OUT && (lastTravel == null || lastTravel == Action.TRAV_OUT)) return@launch
            }

            // Handle midnight split for cross-day sessions
            if (normalizedAction == Action.CLOCK_OUT && lastCheck == Action.CLOCK_IN && lastCheckTs != null) {
                var currentSplitTs: Long = lastCheckTs
                if (timestamp > currentSplitTs) {
                    while (!isSameDayForSession(currentSplitTs, timestamp)) {
                        val nextMidnight = dayStartMillis(currentSplitTs) + 24 * 3600 * 1000L
                        databaseHelper.insertEntry(Action.CLOCK_OUT, nextMidnight)
                        databaseHelper.insertEntry(Action.CLOCK_IN, nextMidnight)
                        currentSplitTs = nextMidnight
                    }
                }
            }
            if (normalizedAction == Action.TRAV_OUT && lastTravel == Action.TRAV_IN && lastTravelTs != null) {
                var currentSplitTs: Long = lastTravelTs
                if (timestamp > currentSplitTs) {
                    while (!isSameDayForSession(currentSplitTs, timestamp)) {
                        val nextMidnight = dayStartMillis(currentSplitTs) + 24 * 3600 * 1000L
                        databaseHelper.insertEntry(Action.TRAV_OUT, nextMidnight)
                        databaseHelper.insertEntry(Action.TRAV_IN, nextMidnight)
                        currentSplitTs = nextMidnight
                    }
                }
            }

            // Guard: ONCL, ILL, VAC are limited to once per calendar day
            if (normalizedAction == Action.ONCL || normalizedAction == Action.ILL || normalizedAction == Action.VAC) {
                val todayStart = startOfTodayMillis()
                val todayEnd = todayStart + 24 * 60 * 60 * 1000L - 1
                val todayEntries = databaseHelper.getEntriesInRange(todayStart, todayEnd)
                if (todayEntries.any { it.button_id == normalizedAction }) {
                    return@launch
                }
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

    fun deleteEntriesInRange(start: Long, end: Long) {
        viewModelScope.launch {
            databaseHelper.deleteEntriesInRange(start, end)
        }
    }

    suspend fun countEntriesInRange(start: Long, end: Long): Long {
        return databaseHelper.countEntriesInRange(start, end)
    }

    fun updateEntry(id: Long, action: String, timestamp: Long) {
        viewModelScope.launch {
            val normalizedAction = Action.normalize(action) ?: action
            // Truncate to second
            val truncatedTs = (timestamp / 1000) * 1000
            databaseHelper.updateEntry(id, normalizedAction, truncatedTs)
        }
    }

    fun getEntriesForExport(): List<TimeEntry> = _entries.value

    private fun updateEntriesState(result: List<TimeEntry>) {
        _entries.value = result

        // Group into sessions
        val sorted = result.sortedBy { it.timestamp }
        val sessionList = mutableListOf<TimeSession>()
        var lastClockIn: TimeEntry? = null
        var lastTravIn: TimeEntry? = null

        for (entry in sorted) {
            if (entry.button_id == Action.ONCL || entry.button_id == Action.ILL || entry.button_id == Action.VAC) {
                sessionList.add(TimeSession(singleEntry = entry))
                continue
            }
            when (entry.button_id) {
                Action.CLOCK_IN -> {
                    if (lastClockIn != null) sessionList.add(TimeSession(clockIn = lastClockIn))
                    lastClockIn = entry
                }
                Action.CLOCK_OUT -> {
                    if (lastClockIn != null && isSameDayForSession(lastClockIn.timestamp, entry.timestamp)) {
                        sessionList.add(TimeSession(clockIn = lastClockIn, clockOut = entry))
                    } else {
                        if (lastClockIn != null) sessionList.add(TimeSession(clockIn = lastClockIn))
                        sessionList.add(TimeSession(clockOut = entry))
                    }
                    lastClockIn = null
                }
                Action.TRAV_IN -> {
                    if (lastTravIn != null) sessionList.add(TimeSession(clockIn = lastTravIn))
                    lastTravIn = entry
                }
                Action.TRAV_OUT -> {
                    if (lastTravIn != null && isSameDayForSession(lastTravIn.timestamp, entry.timestamp)) {
                        sessionList.add(TimeSession(clockIn = lastTravIn, clockOut = entry))
                    } else {
                        if (lastTravIn != null) sessionList.add(TimeSession(clockIn = lastTravIn))
                        sessionList.add(TimeSession(clockOut = entry))
                    }
                    lastTravIn = null
                }
                else -> {
                    if (lastClockIn != null) {
                        sessionList.add(TimeSession(clockIn = lastClockIn))
                        lastClockIn = null
                    }
                    if (lastTravIn != null) {
                        sessionList.add(TimeSession(clockIn = lastTravIn))
                        lastTravIn = null
                    }
                    sessionList.add(TimeSession(singleEntry = entry))
                }
            }
        }
        if (lastClockIn != null) {
            sessionList.add(TimeSession(clockIn = lastClockIn))
        }
        if (lastTravIn != null) {
            sessionList.add(TimeSession(clockIn = lastTravIn))
        }
        _sessions.value = sessionList

        // Update counts for the range
        _onclCount.value = result.count { it.button_id == Action.ONCL }
        _illCount.value = result.count { it.button_id == Action.ILL }
        _vacationCount.value = result.count { it.button_id == Action.VAC }

        // Group into weeks
        _weekGroups.value = sessionList.groupBy { Pair(getYear(it.timestamp), getWeekOfYear(it.timestamp)) }
            .asSequence()
            .map { (key, groupSessions) ->
                WeekGroup(key.first, key.second, groupSessions.sortedByDescending { it.timestamp })
            }
            .sortedByDescending { it.year * 100 + it.week }
            .toList()
    }

    fun refreshEntries() {
        // This can be used for manual refresh if needed (e.g. external changes)
        viewModelScope.launch {
            val year = _selectedYear.value
            val start = if (year != null) {
                parseDateToMillis("$year-01-01") ?: 0L
            } else 0L

            val end = if (year != null) {
                (parseDateToMillis("$year-12-31")?.let { it + 24 * 3600 * 1000L }) ?: Long.MAX_VALUE
            } else Long.MAX_VALUE
            
            val entriesInRange = databaseHelper.getEntriesInRange(start, end)
            updateEntriesState(entriesInRange)
            
            // Refresh global button states with targeted queries
            val todayStart = startOfTodayMillis()
            val todayEnd = todayStart + 24 * 60 * 60 * 1000L - 1
            val todayEntries = databaseHelper.getEntriesInRange(todayStart, todayEnd)
            _onclUsedToday.value = todayEntries.any { it.button_id == Action.ONCL }
            _illUsedToday.value = todayEntries.any { it.button_id == Action.ILL }
            _vacationUsedToday.value = todayEntries.any { it.button_id == Action.VAC }
        }
    }

    private fun parseExpandedWeeks(saved: String): Map<String, Boolean> {
        if (saved.isEmpty()) return emptyMap()
        return try {
            saved.split(",").associate {
                val parts = it.split(":")
                parts[0] to parts[1].toBoolean()
            }
        } catch (_: Exception) {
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

    private fun isSameDay(millis1: Long, millis2: Long): Boolean {
        // Use startOfTodayMillis-style arithmetic: both timestamps fall on the same calendar day
        // if they produce the same date components. We use the platform's day-start calculation.
        val day1Start = dayStartMillis(millis1)
        val day2Start = dayStartMillis(millis2)
        return day1Start == day2Start
    }

    private fun isSameDayForSession(start: Long, end: Long): Boolean {
        if (isSameDay(start, end)) return true
        // If end is exactly midnight of the next day, it belongs to the previous day's session
        val startDayStart = dayStartMillis(start)
        return end == startDayStart + 24 * 3600 * 1000L
    }

    private fun dayStartMillis(millis: Long): Long {
        return combineDateAndTime(millis, 0, 0)
    }
}
