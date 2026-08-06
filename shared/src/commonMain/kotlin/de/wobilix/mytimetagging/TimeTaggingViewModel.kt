package de.wobilix.mytimetagging

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.wobilix.mytimetagging.db.TimeEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class TimeTaggingViewModel(
    private val databaseHelper: DatabaseHelper,
    private val settings: Settings,
) : ViewModel() {

    private val _selectedYear = MutableStateFlow<Int?>(getYear(currentTimeMillis()))
    val selectedYear: StateFlow<Int?> = _selectedYear.asStateFlow()

    private val _availableYears = databaseHelper.observeDistinctYears()
        .map { years -> years.map { it.toInt() } }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val availableYears: StateFlow<List<Int>> = _availableYears

    val entries: StateFlow<List<TimeEntry>> = _selectedYear.flatMapLatest { year ->
        val start = if (year != null) {
            parseDateToMillis("$year-01-01") ?: 0L
        } else 0L

        val end = if (year != null) {
            (parseDateToMillis("$year-12-31")?.let { it + 24 * 3600 * 1000L }) ?: Long.MAX_VALUE
        } else Long.MAX_VALUE

        databaseHelper.observeEntriesInRange(start, end)
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val sessions: StateFlow<List<TimeSession>> = entries
        .map { result -> mapEntriesToSessions(result) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val weekGroups: StateFlow<List<WeekGroup>> = sessions
        .map { sessionList -> mapSessionsToWeekGroups(sessionList) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val lastAction: StateFlow<String?> = databaseHelper.observeLastEntry()
        .map { it?.button_id }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val lastClockEntry: StateFlow<TimeEntry?> = databaseHelper.observeLastClockAction()
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val lastCheckAction: StateFlow<String?> = lastClockEntry.map { it?.button_id }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _lastCheckTimestamp = lastClockEntry.map { it?.timestamp }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val lastTravelEntry: StateFlow<TimeEntry?> = databaseHelper.observeLastTravelAction()
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val lastTravelAction: StateFlow<String?> = lastTravelEntry.map { it?.button_id }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _lastTravelTimestamp = lastTravelEntry.map { it?.timestamp }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val todayEntries: StateFlow<List<TimeEntry>> = flow {
        val todayStart = startOfTodayMillis()
        val todayEnd = todayStart + 24 * 60 * 60 * 1000L - 1
        emitAll(databaseHelper.observeEntriesForToday(todayStart, todayEnd))
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val onclUsedToday: StateFlow<Boolean> = todayEntries.map { it.any { e -> e.button_id == Action.ONCL } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val illUsedToday: StateFlow<Boolean> = todayEntries.map { it.any { e -> e.button_id == Action.ILL } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val vacationUsedToday: StateFlow<Boolean> = todayEntries.map { it.any { e -> e.button_id == Action.VAC } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val flxUsedToday: StateFlow<Boolean> = todayEntries.map { it.any { e -> e.button_id == Action.FLX } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val exclusiveActionUsedToday: StateFlow<Boolean> = todayEntries.map { entries ->
        entries.any { it.button_id == Action.ILL || it.button_id == Action.VAC || it.button_id == Action.FLX }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val _deductLunch = MutableStateFlow(settings.getString("deduct_lunch_break", "false").toBoolean())
    val deductLunch: StateFlow<Boolean> = _deductLunch.asStateFlow()

    fun setDeductLunch(enabled: Boolean) {
        _deductLunch.value = enabled
    }

    val monthlyStats: StateFlow<List<MonthStats>> = combine(entries, sessions, deductLunch, settings.halfDayDatesFlow()) { e, s, dl, hd ->
        computeMonthlyStats(e, s, dl, hd)
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val onclCount: StateFlow<Double> = monthlyStats.map { stats -> stats.sumOf { it.onclCount } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0.0)

    val illCount: StateFlow<Double> = monthlyStats.map { stats -> stats.sumOf { it.illCount } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0.0)

    val vacationCount: StateFlow<Double> = monthlyStats.map { stats -> stats.sumOf { it.vacCount } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0.0)

    val flxCount: StateFlow<Double> = monthlyStats.map { stats -> stats.sumOf { it.flxCount } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0.0)

    val totalWorkMillis: StateFlow<Long> = sessions.combine(deductLunch) { s, dl ->
        s.sumOf { it.effectiveDurationMillis(dl) }
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0L)

    val totalWorkDays: StateFlow<Int> = monthlyStats.map { stats ->
        stats.sumOf { it.workDays }
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    val totalTravelMillis: StateFlow<Long> = sessions.combine(deductLunch) { s, dl ->
        s.sumOf { if (it.clockIn?.button_id == Action.TRAV_IN) it.effectiveDurationMillis(dl) else 0L }
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0L)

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
        // Auto-select first year if none selected
        viewModelScope.launch {
            availableYears.collect { years ->
                if (_selectedYear.value == null && years.isNotEmpty()) {
                    _selectedYear.value = years.first()
                }
            }
        }
    }

    private fun mapEntriesToSessions(result: List<TimeEntry>): List<TimeSession> {
        val sorted = result.sortedBy { it.timestamp }
        val sessionList = mutableListOf<TimeSession>()
        var lastClockIn: TimeEntry? = null
        var lastTravIn: TimeEntry? = null

        for (entry in sorted) {
            if (entry.button_id == Action.ONCL || entry.button_id == Action.ILL || entry.button_id == Action.VAC || entry.button_id == Action.FLX) {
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
        return sessionList
    }

    private fun mapSessionsToWeekGroups(sessionList: List<TimeSession>): List<WeekGroup> {
        return sessionList.groupBy { Pair(getYear(it.timestamp), getWeekOfYear(it.timestamp)) }
            .asSequence()
            .map { (key, groupSessions) ->
                WeekGroup(key.first, key.second, groupSessions.sortedByDescending { it.timestamp })
            }
            .sortedByDescending { it.year * 100 + it.week }
            .toList()
    }

    suspend fun importEntries(content: String, fileName: String = ""): Int {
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
            val baseAction = Action.normalize(action) ?: action
            val normalizedAction = databaseHelper.resolveToggle(baseAction)
            
            val lastCheck = lastCheckAction.value
            val lastCheckTs = _lastCheckTimestamp.value
            val lastTravel = lastTravelAction.value
            val lastTravelTs = _lastTravelTimestamp.value

            if (!force) {
                if (normalizedAction == Action.CLOCK_IN && lastCheck == Action.CLOCK_IN) return@launch
                if (normalizedAction == Action.CLOCK_OUT && (lastCheck == null || lastCheck == Action.CLOCK_OUT)) return@launch

                if (normalizedAction == Action.TRAV_IN && lastTravel == Action.TRAV_IN) return@launch
                if (normalizedAction == Action.TRAV_OUT && (lastTravel == null || lastTravel == Action.TRAV_OUT)) return@launch
            }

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

            if (normalizedAction == Action.ONCL) {
                val targetDayStart = dayStartMillis(timestamp)
                val targetDayEnd = targetDayStart + 24 * 60 * 60 * 1000L - 1
                val countToday = databaseHelper.countTodayByActionBlocking(targetDayStart, targetDayEnd, normalizedAction)
                if (countToday > 0) return@launch
            }

            if (normalizedAction == Action.ILL || normalizedAction == Action.VAC || normalizedAction == Action.FLX) {
                val targetDayStart = dayStartMillis(timestamp)
                val targetDayEnd = targetDayStart + 24 * 60 * 60 * 1000L - 1
                val countToday = databaseHelper.countExclusiveActionsTodayBlocking(targetDayStart, targetDayEnd)
                if (countToday > 0) return@launch
            }
            val finalTs = if (normalizedAction in Action.specialActions) {
                dayStartMillis(timestamp)
            } else {
                (timestamp / 1000) * 1000
            }
            databaseHelper.insertEntry(normalizedAction, finalTs)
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
            val finalTs = if (normalizedAction in Action.specialActions) {
                dayStartMillis(timestamp)
            } else {
                (timestamp / 1000) * 1000
            }
            databaseHelper.updateEntry(id, normalizedAction, finalTs)
        }
    }

    fun getEntriesForExport(): List<TimeEntry> = entries.value

    fun refreshEntries() {
        // Since we use reactive observations, this is mostly a no-op now for entries.
        // But we can re-trigger today's calculation if needed by forcing a re-subscription or similar.
        // Actually, for this app, the reactive flows are sufficient.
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
        val lastWeek = weekGroups.value.firstOrNull()
        return lastWeek != null && lastWeek.year == year && lastWeek.week == week
    }

    private fun isSameDay(millis1: Long, millis2: Long): Boolean {
        val day1Start = dayStartMillis(millis1)
        val day2Start = dayStartMillis(millis2)
        return day1Start == day2Start
    }

    private fun isSameDayForSession(start: Long, end: Long): Boolean {
        if (isSameDay(start, end)) return true
        val startDayStart = dayStartMillis(start)
        return end == startDayStart + 24 * 3600 * 1000L
    }
}

