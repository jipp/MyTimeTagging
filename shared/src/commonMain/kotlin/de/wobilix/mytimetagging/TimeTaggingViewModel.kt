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
    private val settings: Settings
) : ViewModel() {

    private val _startDateMillis = MutableStateFlow(
        settings.getLong("start_date_millis", startOfTodayMillis())
    )
    val startDateMillis: StateFlow<Long> = _startDateMillis.asStateFlow()

    private val _endDateMillis = MutableStateFlow(
        settings.getLong("end_date_millis", currentTimeMillis() + 86400000)
    )
    val endDateMillis: StateFlow<Long> = _endDateMillis.asStateFlow()

    private val _entries = MutableStateFlow<List<TimeEntry>>(emptyList())
    val entries: StateFlow<List<TimeEntry>> = _entries.asStateFlow()

    private val _lastAction = MutableStateFlow<String?>(null)
    val lastAction: StateFlow<String?> = _lastAction.asStateFlow()

    private val _onclUsedInRange = MutableStateFlow(false)
    val onclUsedInRange: StateFlow<Boolean> = _onclUsedInRange.asStateFlow()

    val lunchMinutes: Int get() = settings.getInt("lunch_minutes", 30)

    init {
        refreshEntries()
    }

    fun setStartDate(millis: Long) {
        _startDateMillis.value = millis
        settings.putLong("start_date_millis", millis)
        refreshEntries()
    }

    fun setEndDate(millis: Long) {
        _endDateMillis.value = millis
        settings.putLong("end_date_millis", millis)
        refreshEntries()
    }

    fun setLunchMinutes(minutes: Int) {
        settings.putInt("lunch_minutes", minutes)
    }

    fun insertEntry(action: String) {
        viewModelScope.launch {
            databaseHelper.insertEntry(action, currentTimeMillis())
            refreshEntries()
        }
    }

    fun deleteEntry(id: Long) {
        viewModelScope.launch {
            databaseHelper.deleteEntry(id)
            refreshEntries()
        }
    }

    fun updateEntry(id: Long, action: String, timestamp: Long) {
        viewModelScope.launch {
            databaseHelper.updateEntry(id, action, timestamp)
            refreshEntries()
        }
    }

    fun getEntriesForExport(): List<TimeEntry> = _entries.value

    suspend fun getEntriesForRange(start: Long, end: Long): List<TimeEntry> {
        return databaseHelper.getEntriesInRange(start, end)
    }

    fun refreshEntries() {
        viewModelScope.launch {
            val start = _startDateMillis.value
            val end = _endDateMillis.value
            val result = databaseHelper.getEntriesInRange(start, end)
            _entries.value = result
            _lastAction.value = result.firstOrNull { it.button_id != Action.ONCL }?.button_id
            _onclUsedInRange.value = databaseHelper.hasOnclInRange(start, end)
        }
    }
}
