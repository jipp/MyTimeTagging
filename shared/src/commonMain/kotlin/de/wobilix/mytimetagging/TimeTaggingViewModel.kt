package de.wobilix.mytimetagging

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.wobilix.mytimetagging.db.TimeEntry
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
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
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val availableYears: StateFlow<List<Int>> = _availableYears

    val entries: StateFlow<List<TimeEntry>> = _selectedYear.flatMapLatest { year ->
        val start = if (year != null) {
            parseDateToMillis("$year-01-01") ?: 0L
        } else 0L

        val end = if (year != null) {
            (parseDateToMillis("$year-12-31")?.let { (it + 24 * 3600 * 1000L) }) ?: Long.MAX_VALUE
        } else Long.MAX_VALUE

        databaseHelper.observeEntriesInRange(start, end)
    }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sessions: StateFlow<List<TimeSession>> = entries
        .map { result -> mapEntriesToSessions(result) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val weekGroups: StateFlow<List<WeekGroup>> = sessions
        .map { sessionList -> mapSessionsToWeekGroups(sessionList) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val lastAction: StateFlow<String?> = databaseHelper.observeLastEntry()
        .map { it?.button_id }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val lastClockEntry: StateFlow<TimeEntry?> = databaseHelper.observeLastClockAction()
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val lastCheckAction: StateFlow<String?> = lastClockEntry.map { it?.button_id }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val activeCheckInTimestamp: StateFlow<Long?> = lastClockEntry.map {
        if (it?.button_id == Action.CLOCK_IN) it.timestamp else null
    }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val lastTravelEntry: StateFlow<TimeEntry?> = databaseHelper.observeLastTravelAction()
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val lastTravelAction: StateFlow<String?> = lastTravelEntry.map { it?.button_id }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val activeTravelTimestamp: StateFlow<Long?> = lastTravelEntry.map {
        if (it?.button_id == Action.TRAV_IN) it.timestamp else null
    }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _todayRange = MutableStateFlow(
        startOfTodayMillis() to (startOfTodayMillis() + 24 * 60 * 60 * 1000L - 1),
    )

    private val todayEntries: StateFlow<List<TimeEntry>> = _todayRange.flatMapLatest { (start, end) ->
        databaseHelper.observeEntriesForToday(start, end)
    }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())


    val onclUsedToday: StateFlow<Boolean> = todayEntries.map { it.any { e -> e.button_id == Action.ONCL } }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), initialValue = false)


    val illUsedToday: StateFlow<Boolean> = todayEntries.map { it.any { e -> e.button_id == Action.ILL } }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), initialValue = false)

    val vacationUsedToday: StateFlow<Boolean> = todayEntries.map { it.any { e -> e.button_id == Action.VAC } }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), initialValue = false)

    val flxUsedToday: StateFlow<Boolean> = todayEntries.map { it.any { e -> e.button_id == Action.FLX } }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), initialValue = false)

    val exclusiveActionUsedToday: StateFlow<Boolean> = todayEntries.map { entries ->
        entries.any { it.button_id == Action.ILL || it.button_id == Action.VAC || it.button_id == Action.FLX }
    }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), initialValue = false)

    val isWeekdayToday: StateFlow<Boolean> = _todayRange.map { (start, _) ->
        isWeekday(start)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), isWeekday(currentTimeMillis()))



    private val _deductLunch = MutableStateFlow(settings.getString("deduct_lunch_break", "false").toBoolean())
    val deductLunch: StateFlow<Boolean> = _deductLunch.asStateFlow()

    fun setDeductLunch(enabled: Boolean) {
        _deductLunch.value = enabled
    }

    val monthlyStats: StateFlow<List<MonthStats>> = combine(entries, sessions, deductLunch, settings.halfDayDatesFlow()) { e, s, dl, hd ->
        computeMonthlyStats(e, s, dl, hd)
    }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val onclCount: StateFlow<Double> = monthlyStats.map { stats -> stats.sumOf { it.onclCount } }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val illCount: StateFlow<Double> = monthlyStats.map { stats -> stats.sumOf { it.illCount } }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val vacationCount: StateFlow<Double> = monthlyStats.map { stats -> stats.sumOf { it.vacCount } }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val flxCount: StateFlow<Double> = monthlyStats.map { stats -> stats.sumOf { it.flxCount } }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val totalWorkMillis: StateFlow<Long> = sessions.combine(deductLunch) { s, dl ->
        s.sumOf { it.effectiveDurationMillis(dl) }
    }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    val totalWorkDays: StateFlow<Int> = monthlyStats.map { stats ->
        stats.sumOf { it.workDays }
    }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val totalTravelMillis: StateFlow<Long> = sessions.combine(deductLunch) { s, dl ->
        s.sumOf { if (it.clockIn?.button_id == Action.TRAV_IN) it.effectiveDurationMillis(dl) else 0L }
    }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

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

    private val _selectedFilters = MutableStateFlow<Set<String>>(emptySet())
    val selectedFilters: StateFlow<Set<String>> = _selectedFilters.asStateFlow()

    val filteredWeekGroups: StateFlow<List<WeekGroup>> = combine(weekGroups, selectedFilters) { groups, filters ->
        if (filters.isEmpty()) return@combine groups
        groups.map { group ->
            group.copy(sessions = group.sessions.filter { session ->
                session.singleEntry?.button_id in filters ||
                session.clockIn?.button_id in filters ||
                session.clockOut?.button_id in filters
            })
        }.filter { it.sessions.isNotEmpty() }
    }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredTotalMillis: StateFlow<Long> = combine(sessions, selectedFilters, deductLunch) { s, filters, dl ->
        val targetSessions = if (filters.isEmpty()) s else s.filter { session ->
            session.singleEntry?.button_id in filters ||
            session.clockIn?.button_id in filters ||
            session.clockOut?.button_id in filters
        }
        targetSessions.sumOf { it.effectiveDurationMillis(dl) }
    }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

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
        checkAutoExport()
    }

    private fun checkAutoExport() {
        viewModelScope.launch {
            val lastMonth = settings.getString("last_auto_export_month", "")
            val now = currentTimeMillis()
            val currentMonth = "${getYear(now)}-${getMonth(now)}"

            if (lastMonth.isNotEmpty() && lastMonth != currentMonth) {
                val folder = settings.getString("export_folder", "")
                if (folder.isNotEmpty()) {
                    val prevMonthTs = startOfMonthMillis() - 24 * 3600 * 1000L
                    val start = startOfMonthForPlatform(prevMonthTs)
                    val end = endOfMonthForPlatform(prevMonthTs)
                    performExport(start, end)
                }
            }
            settings.putString("last_auto_export_month", currentMonth)
        }
    }

    suspend fun performExport(start: Long, end: Long): String? {
        val entriesInRange = databaseHelper.getEntriesInRange(start, end)
        if (entriesInRange.isEmpty()) return null

        val formatStr = settings.getString("export_format", ExportFormat.JSON.name)
        val format = try { ExportFormat.valueOf(formatStr) } catch (_: Exception) { ExportFormat.JSON }
        val content = buildExport(entriesInRange, format)

        val startDate = formatDateYYYYMMDD(start)
        val endDate = formatDateYYYYMMDD(end - 1000L)
        val fileName = "mytimetagging_$startDate" + "_$endDate.${exportFileExtension(format)}"
        val folderPath = settings.getString("export_folder", "")

        return saveFileToExportFolder(fileName, content, folderPath)
    }

    private fun mapEntriesToSessions(result: List<TimeEntry>): List<TimeSession> {
        val sessionList = mutableListOf<TimeSession>()
        var lastClockIn: TimeEntry? = null
        var lastTravIn: TimeEntry? = null

        for (entry in result) {
            if (entry.button_id == Action.ONCL || entry.button_id == Action.ILL || entry.button_id == Action.VAC || entry.button_id == Action.FLX) {
                sessionList.add(TimeSession(singleEntry = entry))
                continue
            }
            when (entry.button_id) {
                Action.CLOCK_IN -> {
                    if (lastClockIn != null) {
            sessionList.add(TimeSession(clockIn = lastClockIn))
        }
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
        return sessionList.groupBy { Pair(getWeekYear(it.timestamp), getWeekOfYear(it.timestamp)) }
            .asSequence()
            .map { (key, groupSessions) ->
                WeekGroup(
                    year = key.first,
                    week = key.second,
                    sessions = groupSessions.sortedByDescending { it.timestamp }
                )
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

    fun setTodayOverride(millis: Long) {
        val start = dayStartMillis(millis)
        val end = start + 24 * 3600 * 1000L - 1
        _todayRange.value = start to end
    }

    fun insertEntry(action: String, timestamp: Long = currentTimeMillis(), force: Boolean = false) {
        viewModelScope.launch {
            databaseHelper.smartInsert(action, timestamp, force)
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

    fun toggleFilter(action: String) {
        val current = _selectedFilters.value
        _selectedFilters.value = if (current.contains(action)) {
            current - action
        } else {
            current + action
        }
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

    fun clearForTest() {
        onCleared()
    }

}

