package de.wobilix.mytimetagging

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import androidx.lifecycle.viewModelScope
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class TimeTaggingViewModelTest {

    private lateinit var db: DatabaseHelper
    private lateinit var settings: Settings
    private lateinit var viewModel: TimeTaggingViewModel

    @BeforeTest
    fun setup() {
        val testDispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(testDispatcher)
        db = createTestDatabaseHelper(testDispatcher)
        settings = createTestSettings()
        viewModel = TimeTaggingViewModel(db, settings)

        // Start collection of StateFlows so they update immediately (Working with WhileSubscribed)
        viewModel.viewModelScope.launch { viewModel.entries.collect {} }
        viewModel.viewModelScope.launch { viewModel.sessions.collect {} }
        viewModel.viewModelScope.launch { viewModel.lastAction.collect {} }
        viewModel.viewModelScope.launch { viewModel.lastCheckAction.collect {} }
        viewModel.viewModelScope.launch { viewModel.lastTravelAction.collect {} }
        viewModel.viewModelScope.launch { viewModel.onclUsedToday.collect {} }
        viewModel.viewModelScope.launch { viewModel.illUsedToday.collect {} }
        viewModel.viewModelScope.launch { viewModel.vacationUsedToday.collect {} }
        viewModel.viewModelScope.launch { viewModel.flxUsedToday.collect {} }
        viewModel.viewModelScope.launch { viewModel.exclusiveActionUsedToday.collect {} }
        viewModel.viewModelScope.launch { viewModel.totalTravelMillis.collect {} }
        viewModel.viewModelScope.launch { viewModel.totalWorkMillis.collect {} }
        viewModel.viewModelScope.launch { viewModel.filteredWeekGroups.collect {} }
        viewModel.viewModelScope.launch { viewModel.filteredTotalMillis.collect {} }
    }

    @AfterTest
    fun teardown() {
        viewModel.clearForTest()
        Dispatchers.resetMain()
    }

    @Test
    fun initialState() {
        assertTrue(viewModel.entries.value.isEmpty())
        assertNull(viewModel.lastAction.value)
        assertNull(viewModel.lastCheckAction.value)
        assertNotNull(viewModel.selectedYear.value)
    }

    @Test
    fun selectedYearDefaultsToCurrentYear() {
        assertEquals(getYear(currentTimeMillis()), viewModel.selectedYear.value)
    }

    @Test
    fun setSelectedYearToNull() {
        viewModel.setSelectedYear(null)
        assertNull(viewModel.selectedYear.value)
    }

    @Test
    fun insertAndQueryBlocking() {
        val now = currentTimeMillis()
        db.insertEntryBlocking(Action.CLOCK_IN, now)
        db.insertEntryBlocking(Action.CLOCK_OUT, now + 1000L)

        val entries = db.getEntriesInRangeBlocking(0L, Long.MAX_VALUE)
        assertEquals(2, entries.size)
    }

    @Test
    fun getEntriesForExport() = runTest {
        val now = currentTimeMillis()
        db.insertEntryBlocking(Action.CLOCK_IN, now)
        db.insertEntryBlocking(Action.CLOCK_OUT, now + 1000L)

        val exported = viewModel.getEntriesForExport()
        assertEquals(2, exported.size)
    }

    @Test
    fun lastActionShowsActualLast() = runTest {
        val now = currentTimeMillis()
        db.insertEntryBlocking(Action.CLOCK_IN, now)
        db.insertEntryBlocking(Action.ILL, now + 1000L)

        assertEquals(Action.ILL, viewModel.lastAction.value)
    }

    @Test
    fun lastCheckActionFiltersSpecialActions() = runTest {
        val now = currentTimeMillis()
        db.insertEntryBlocking(Action.CLOCK_IN, now)
        db.insertEntryBlocking(Action.ONCL, now + 1000L)

        assertEquals(Action.CLOCK_IN, viewModel.lastCheckAction.value)
    }

    @Test
    fun lastCheckActionIsNullIfNoCheckActions() = runTest {
        val now = currentTimeMillis()
        db.insertEntryBlocking(Action.ONCL, now)

        assertNull(viewModel.lastCheckAction.value)
    }

    @Test
    fun lastTravelActionTracksTravel() = runTest {
        val mon = parseDateToMillis("2026-07-06")!! + 10 * 3600 * 1000L
        viewModel.insertEntry(Action.TRAV_IN, mon)
        assertEquals(Action.TRAV_IN, viewModel.lastTravelAction.value)

        viewModel.insertEntry(Action.TRAV_OUT, mon + 1000L)
        assertEquals(Action.TRAV_OUT, viewModel.lastTravelAction.value)
    }

    @Test
    fun lastTravelActionIndependentOfCheckAction() = runTest {
        val mon = parseDateToMillis("2026-07-06")!! + 10 * 3600 * 1000L
        viewModel.insertEntry(Action.CLOCK_IN, mon)
        viewModel.insertEntry(Action.TRAV_IN, mon + 1000L)

        assertEquals(Action.CLOCK_IN, viewModel.lastCheckAction.value)
        assertEquals(Action.TRAV_IN, viewModel.lastTravelAction.value)
    }

    @Test
    fun importEntriesWorks() {
        val json = """
            [
                {"action":"Clock-in","timestamp":"01.07.2026, 10:00"},
                {"action":"Clock-out","timestamp":"01.07.2026, 12:00"}
            ]
        """.trimIndent()

        runBlocking {
            viewModel.importEntries(json, "test.json")
        }

        assertEquals(2, db.getEntriesInRangeBlocking(0, Long.MAX_VALUE).size)
    }

    @Test
    fun importEntriesNormalizesActions() {
        val json = """
            [
                {"action":"ONCL","timestamp":"01.07.2026, 07:00"},
                {"action":"ILL","timestamp":"02.07.2026, 07:00"},
                {"action":"Vacation","timestamp":"03.07.2026, 07:00"},
                {"action":"Flex","timestamp":"06.07.2026, 07:00"}
            ]
        """.trimIndent()

        runBlocking {
            viewModel.importEntries(json, "test.json")
        }

        val entries = db.getEntriesInRangeBlocking(0, Long.MAX_VALUE)
        assertEquals(4, entries.size)
        assertTrue(entries.any { it.button_id == Action.ONCL })
        assertTrue(entries.any { it.button_id == Action.ILL })
        assertTrue(entries.any { it.button_id == Action.VAC })
        assertTrue(entries.any { it.button_id == Action.FLX })
    }

    @Test
    fun importEntriesAvoidsDuplicates() {
        val timestamp = parseTimestamp("01.07.2026, 10:00", null, null)!!
        val truncated = (timestamp / 1000) * 1000
        db.insertEntryBlocking(Action.CLOCK_IN, truncated)

        val json = """
            [
                {"action":"Clock-in","timestamp":"01.07.2026, 10:00"},
                {"action":"Clock-out","timestamp":"01.07.2026, 12:00"}
            ]
        """.trimIndent()

        runBlocking {
            viewModel.importEntries(json, "test.json")
        }

        assertEquals(2, db.getEntriesInRangeBlocking(0, Long.MAX_VALUE).size)
    }

    @Test
    fun importEntriesHandlesWhitespaceInJson() {
        val json = """
            [
                {"action": "Clock-in", "timestamp": "01.07.2026, 10:00"},
                {"action": "Clock-out", "timestamp": "01.07.2026, 12:00"}
            ]
        """.trimIndent()

        runBlocking {
            viewModel.importEntries(json, "test.json")
        }

        assertEquals(2, db.getEntriesInRangeBlocking(0, Long.MAX_VALUE).size)
    }

    @Test
    fun onclUsedTodayInitiallyFalse() {
        assertFalse(viewModel.onclUsedToday.value)
    }

    @Test
    fun illUsedTodayInitiallyFalse() {
        assertFalse(viewModel.illUsedToday.value)
    }

    @Test
    fun vacationUsedTodayInitiallyFalse() {
        assertFalse(viewModel.vacationUsedToday.value)
    }

    @Test
    fun flxUsedTodayInitiallyFalse() {
        assertFalse(viewModel.flxUsedToday.value)
    }

    @Test
    fun onclUsedTodayTrueAfterInsert() = runTest {
        val mon = parseDateToMillis("2026-07-06")!! + 10 * 3600 * 1000L
        viewModel.setTodayOverride(mon)
        viewModel.insertEntry(Action.ONCL, mon)
        assertTrue(viewModel.onclUsedToday.value)
    }

    @Test
    fun illUsedTodayTrueAfterInsert() = runTest {
        val mon = parseDateToMillis("2026-07-06")!! + 10 * 3600 * 1000L
        viewModel.setTodayOverride(mon)
        viewModel.insertEntry(Action.ILL, mon)
        assertTrue(viewModel.illUsedToday.value)
    }

    @Test
    fun vacationUsedTodayTrueAfterInsert() = runTest {
        val mon = parseDateToMillis("2026-07-06")!! + 10 * 3600 * 1000L
        viewModel.setTodayOverride(mon)
        viewModel.insertEntry(Action.VAC, mon)
        assertTrue(viewModel.vacationUsedToday.value)
    }

    @Test
    fun flxUsedTodayTrueAfterInsert() = runTest {
        val mon = parseDateToMillis("2026-07-06")!! + 10 * 3600 * 1000L
        viewModel.setTodayOverride(mon)
        viewModel.insertEntry(Action.FLX, mon)
        assertTrue(viewModel.flxUsedToday.value)
    }

    @Test
    fun onclDoesNotAffectIllStatus() = runTest {
        val mon = parseDateToMillis("2026-07-06")!! + 10 * 3600 * 1000L
        viewModel.setTodayOverride(mon)
        viewModel.insertEntry(Action.ONCL, mon)
        assertTrue(viewModel.onclUsedToday.value)
        assertFalse(viewModel.illUsedToday.value)
    }

    @Test
    fun onclYesterdayDoesNotDisableToday() = runTest {
        val yesterday = startOfTodayMillis() - 1000L
        db.insertEntryBlocking(Action.ONCL, yesterday)
        assertFalse(viewModel.onclUsedToday.value)
    }

    @Test
    fun onclDoesNotAffectCheckState() = runTest {
        val mon = parseDateToMillis("2026-07-06")!! + 10 * 3600 * 1000L
        viewModel.insertEntry(Action.ONCL, mon)
        assertNull(viewModel.lastCheckAction.value)
    }

    @Test
    fun onclReEnabledAfterDelete() = runTest {
        val mon = parseDateToMillis("2026-07-06")!! + 10 * 3600 * 1000L
        viewModel.setTodayOverride(mon)
        viewModel.insertEntry(Action.ONCL, mon)
        assertTrue(viewModel.onclUsedToday.value)

        val entries = viewModel.entries.value
        val onclEntry = entries.firstOrNull { it.button_id == Action.ONCL }
        if (onclEntry != null) {
            viewModel.deleteEntry(onclEntry.id)
            assertFalse(viewModel.onclUsedToday.value)
        }
    }

    @Test
    fun specialActionsSavedAtMidnight() = runTest {
        val mon = parseDateToMillis("2026-07-06")!! + 10 * 3600 * 1000L
        val midnight = dayStartMillis(mon)
        
        viewModel.insertEntry(Action.ONCL, mon)
        
        val entries = viewModel.entries.value
        val onclEntry = entries.first { it.button_id == Action.ONCL }
        assertEquals(midnight, onclEntry.timestamp)
    }

    @Test
    fun weekExpansionStatePersists() {
        viewModel.toggleShowWeekExpansion(2026, 1)
        val showState = viewModel.showExpandedWeeks.value["2026-1"]
        assertNotNull(showState)

        viewModel.toggleEditWeekExpansion(2026, 2)
        val editState = viewModel.editExpandedWeeks.value["2026-2"]
        assertNotNull(editState)

        // New ViewModel with same settings should restore state
        val newViewModel = TimeTaggingViewModel(db, settings)
        assertEquals(showState, newViewModel.showExpandedWeeks.value["2026-1"])
        assertEquals(editState, newViewModel.editExpandedWeeks.value["2026-2"])

        // Show and Edit states are independent
        assertNull(newViewModel.showExpandedWeeks.value["2026-2"])
        assertNull(newViewModel.editExpandedWeeks.value["2026-1"])
    }

    @Test
    fun sessionPairingSameDayOnly() = runTest {
        // Monday clock-in, Tuesday clock-out — should NOT pair
        val monday = parseDateToMillis("2026-07-06")!! + 9 * 3600 * 1000L  // Mon 09:00
        val tuesday = parseDateToMillis("2026-07-07")!! + 17 * 3600 * 1000L // Tue 17:00

        db.insertEntryBlocking(Action.CLOCK_IN, monday)
        db.insertEntryBlocking(Action.CLOCK_OUT, tuesday)

        val sessions = viewModel.sessions.value
        // Should have 2 unpaired sessions, not 1 paired session
        assertEquals(2, sessions.size)
        // No session should have a duration (cross-day pairing blocked)
        val totalDuration = sessions.sumOf { it.durationMillis }
        assertEquals(0L, totalDuration)
    }

    @Test
    fun sessionPairingSameDayWorks() = runTest {
        // Same day clock-in and clock-out — should pair
        val clockIn = parseDateToMillis("2026-07-06")!! + 9 * 3600 * 1000L  // 09:00
        val clockOut = parseDateToMillis("2026-07-06")!! + 17 * 3600 * 1000L // 17:00

        db.insertEntryBlocking(Action.CLOCK_IN, clockIn)
        db.insertEntryBlocking(Action.CLOCK_OUT, clockOut)

        val sessions = viewModel.sessions.value
        assertEquals(1, sessions.size)
        val duration = sessions[0].durationMillis
        assertEquals(8 * 3600 * 1000L, duration) // 8 hours
    }

    @Test
    fun crossDayClockingSplitsAtMidnight() = runTest {
        val monday = parseDateToMillis("2026-07-06")!! + 22 * 3600 * 1000L  // Mon 22:00
        val tuesday = parseDateToMillis("2026-07-07")!! + 2 * 3600 * 1000L  // Tue 02:00

        // Perform Clock-in on Monday
        viewModel.insertEntry(Action.CLOCK_IN, monday)

        // Perform Clock-out on Tuesday
        viewModel.insertEntry(Action.CLOCK_OUT, tuesday)

        val entries = viewModel.entries.value.sortedWith(compareBy({ it.timestamp }, { it.id }))
        // Should have 4 entries now:
        // 1. Mon 22:00 IN
        // 2. Tue 00:00:00 OUT (Generated)
        // 3. Tue 00:00:00 IN (Generated)
        // 4. Tue 02:00 OUT
        assertEquals(4, entries.size)
        
        assertEquals(Action.CLOCK_IN, entries[0].button_id)
        assertEquals(monday, entries[0].timestamp)

        assertEquals(Action.CLOCK_OUT, entries[1].button_id)
        val midnight = parseDateToMillis("2026-07-07")!!
        assertEquals(midnight, entries[1].timestamp)

        assertEquals(Action.CLOCK_IN, entries[2].button_id)
        assertEquals(midnight, entries[2].timestamp)

        assertEquals(Action.CLOCK_OUT, entries[3].button_id)
        assertEquals(tuesday, entries[3].timestamp)

        // Verify sessions are paired correctly
        val sessions = viewModel.sessions.value
        assertEquals(2, sessions.size)
        // Both sessions should have duration
        assertTrue(sessions.all { it.durationMillis > 0 })
    }

    @Test
    fun crossDayClockingSplitsAtMidnightExactly24h() = runTest {
        val clockIn = parseDateToMillis("2026-07-06")!! + 22 * 3600 * 1000L  // Mon 22:00
        val clockOut = parseDateToMillis("2026-07-07")!! + 2 * 3600 * 1000L  // Tue 02:00

        viewModel.insertEntry(Action.CLOCK_IN, clockIn)
        viewModel.insertEntry(Action.CLOCK_OUT, clockOut)

        val entries = viewModel.entries.value.sortedWith(compareBy({ it.timestamp }, { it.id }))
        // Should split at midnight:
        // 1. Mon 22:00 IN
        // 2. Tue 00:00 OUT (Exactly midnight)
        // 3. Tue 00:00 IN (Exactly midnight)
        // 4. Tue 02:00 OUT

        assertEquals(4, entries.size)
        assertEquals(Action.CLOCK_OUT, entries[1].button_id)
        val midnight = parseDateToMillis("2026-07-07")!!
        assertEquals(midnight, entries[1].timestamp)
        assertEquals(Action.CLOCK_IN, entries[2].button_id)
        assertEquals(midnight, entries[2].timestamp)

        val sessions = viewModel.sessions.value
        assertEquals(2, sessions.size)
        // First session: 22:00 to 24:00 (2h)
        assertEquals(2 * 3600 * 1000L, sessions.find { it.clockIn?.timestamp == clockIn }?.durationMillis)
    }

    @Test
    fun sessionEndingAtMidnightPairsWithStartDay() = runTest {
        val start = parseDateToMillis("2026-07-06")!! + 9 * 3600 * 1000L // 09:00
        val end = parseDateToMillis("2026-07-07")!! // 00:00 next day (Midnight)

        db.insertEntryBlocking(Action.CLOCK_IN, start)
        db.insertEntryBlocking(Action.CLOCK_OUT, end)

        val sessions = viewModel.sessions.value
        assertEquals(1, sessions.size, "Should pair because end is exactly midnight of next day")
        assertEquals(15 * 3600 * 1000L, sessions[0].durationMillis)
    }

    @Test
    fun insertEntryNormalizesAction() = runTest {
        val mon = parseDateToMillis("2026-07-06")!! + 10 * 3600 * 1000L
        viewModel.insertEntry("vacation", mon)

        val entries = viewModel.entries.value
        assertTrue(entries.any { it.button_id == Action.VAC })
    }

    @Test
    fun updateEntryNormalizesAction() = runTest {
        val mon = parseDateToMillis("2026-07-06")!! + 10 * 3600 * 1000L
        viewModel.insertEntry(Action.CLOCK_IN, mon)

        val entry = viewModel.entries.value.first()
        viewModel.updateEntry(entry.id, "vacation", mon)

        val updated = viewModel.entries.value.first()
        assertEquals(Action.VAC, updated.button_id)
    }

    @Test
    fun travelNormalization() = runTest {
        val now = currentTimeMillis()
        viewModel.insertEntry("trav-in", now)
        assertEquals(Action.TRAV_IN, viewModel.entries.value.first().button_id)

        val entryId = viewModel.entries.value.first().id
        viewModel.updateEntry(entryId, "trav-out", now + 1000L)
        assertEquals(Action.TRAV_OUT, viewModel.entries.value.first().button_id)
    }

    @Test
    fun onclGuardBlocksSecondInsertSameDay() = runTest {
        val mon = parseDateToMillis("2026-07-06")!! + 10 * 3600 * 1000L
        viewModel.setTodayOverride(mon)
        viewModel.insertEntry(Action.ONCL, mon)
        assertTrue(viewModel.onclUsedToday.value)

        // Attempt a second insert on the same day
        viewModel.insertEntry(Action.ONCL, mon + 60_000L)

        val allEntries = db.getEntriesInRangeBlocking(0, Long.MAX_VALUE)
        assertEquals(1, allEntries.count { it.button_id == Action.ONCL })
    }

    @Test
    fun illGuardBlocksSecondInsertSameDay() = runTest {
        val mon = parseDateToMillis("2026-07-06")!! + 10 * 3600 * 1000L
        viewModel.setTodayOverride(mon)
        viewModel.insertEntry(Action.ILL, mon)

        viewModel.insertEntry(Action.ILL, mon + 60_000L)

        val allEntries = db.getEntriesInRangeBlocking(0, Long.MAX_VALUE)
        assertEquals(1, allEntries.count { it.button_id == Action.ILL })
    }

    @Test
    fun vacGuardBlocksSecondInsertSameDay() = runTest {
        val mon = parseDateToMillis("2026-07-06")!! + 10 * 3600 * 1000L
        viewModel.setTodayOverride(mon)
        viewModel.insertEntry(Action.VAC, mon)

        viewModel.insertEntry(Action.VAC, mon + 60_000L)

        val allEntries = db.getEntriesInRangeBlocking(0, Long.MAX_VALUE)
        assertEquals(1, allEntries.count { it.button_id == Action.VAC })
    }

    @Test
    fun flxGuardBlocksSecondInsertSameDay() = runTest {
        val mon = parseDateToMillis("2026-07-06")!! + 10 * 3600 * 1000L
        viewModel.setTodayOverride(mon)
        viewModel.insertEntry(Action.FLX, mon)

        viewModel.insertEntry(Action.FLX, mon + 60_000L)

        val allEntries = db.getEntriesInRangeBlocking(0, Long.MAX_VALUE)
        assertEquals(1, allEntries.count { it.button_id == Action.FLX })
    }

    @Test
    fun specialActionsAreMutuallyExclusive() = runTest {
        // Use a Wednesday to be absolutely sure it's a weekday
        val wed = parseDateToMillis("2026-07-08")!! + 10 * 3600 * 1000L
        viewModel.setTodayOverride(wed)
        // Insert VAC
        viewModel.insertEntry(Action.VAC, wed)
        advanceUntilIdle()
        
        val vacUsed = viewModel.vacationUsedToday.value
        assertTrue(vacUsed, "VAC should be used today")
        assertTrue(viewModel.exclusiveActionUsedToday.value, "Exclusive action should be used today")

        // Attempt to insert ILL on the same day - should be blocked
        viewModel.insertEntry(Action.ILL, wed + 1000L)
        advanceUntilIdle()
        assertFalse(viewModel.illUsedToday.value, "ILL should be blocked by VAC")

        // Attempt to insert FLX on the same day - should be blocked
        viewModel.insertEntry(Action.FLX, wed + 2000L)
        advanceUntilIdle()
        assertFalse(viewModel.flxUsedToday.value, "FLX should be blocked by VAC")

        val allEntries = db.getEntriesInRangeBlocking(0, Long.MAX_VALUE)
        assertEquals(1, allEntries.size, "Only VAC should be in DB")
        assertEquals(Action.VAC, allEntries[0].button_id)
    }

    @Test
    fun onclGuardAllowsInsertNextDay() = runTest {
        // Insert ONCL yesterday
        val yesterday = startOfTodayMillis() - 1000L
        db.insertEntryBlocking(Action.ONCL, yesterday)

        // Should be allowed to insert today
        viewModel.insertEntry(Action.ONCL, currentTimeMillis())

        val allEntries = db.getEntriesInRangeBlocking(0, Long.MAX_VALUE)
        assertEquals(2, allEntries.count { it.button_id == Action.ONCL })
    }

    @Test
    fun externalInsertUpdatesLastCheckAction() = runTest {
        // Simulate a CLI/shortcut inserting directly into the database
        val now = currentTimeMillis()
        db.insertEntryBlocking(Action.CLOCK_IN, now)

        assertEquals(Action.CLOCK_IN, viewModel.lastCheckAction.value)
    }

    @Test
    fun externalInsertUpdatesLastTravelAction() = runTest {
        val now = currentTimeMillis()
        db.insertEntryBlocking(Action.TRAV_IN, now)

        assertEquals(Action.TRAV_IN, viewModel.lastTravelAction.value)
    }

    @Test
    fun externalInsertUpdatesOnclUsedToday() = runTest {
        val mon = parseDateToMillis("2026-07-06")!! + 10 * 3600 * 1000L
        viewModel.setTodayOverride(mon)
        db.insertEntryBlocking(Action.ONCL, mon)

        assertTrue(viewModel.onclUsedToday.value)
    }

    @Test
    fun differentSpecialActionsIndependent() = runTest {
        val mon = parseDateToMillis("2026-07-06")!! + 10 * 3600 * 1000L
        viewModel.setTodayOverride(mon)
        viewModel.insertEntry(Action.ONCL, mon)

        // ONCL blocked, but ILL and VAC still allowed
        assertTrue(viewModel.onclUsedToday.value)
        assertFalse(viewModel.illUsedToday.value)
        assertFalse(viewModel.vacationUsedToday.value)

        viewModel.insertEntry(Action.ILL, mon + 1000L)

        assertTrue(viewModel.illUsedToday.value)
        assertFalse(viewModel.vacationUsedToday.value)
    }

    @Test
    fun bulkDeleteRemovesEntriesInRange() {
        val base = parseDateToMillis("2026-07-01")!! + 9 * 3600 * 1000L
        db.insertEntryBlocking(Action.CLOCK_IN, base)
        db.insertEntryBlocking(Action.CLOCK_OUT, base + 8 * 3600 * 1000L)
        db.insertEntryBlocking(Action.CLOCK_IN, base + 24 * 3600 * 1000L)
        db.insertEntryBlocking(Action.CLOCK_OUT, base + 32 * 3600 * 1000L)

        // Delete only first day (Jul 1)
        val start = parseDateToMillis("2026-07-01")!!
        val end = start + 24 * 3600 * 1000L

        runBlocking { db.deleteEntriesInRange(start, end) }

        val remaining = db.getEntriesInRangeBlocking(0, Long.MAX_VALUE)
        assertEquals(2, remaining.size)
        // Only Jul 2 entries remain
        assertTrue(remaining.all { formatDateYYYYMMDD(it.timestamp) == "20260702" })
    }

    @Test
    fun bulkDeleteReturnsCorrectCount() {
        val base = parseDateToMillis("2026-07-01")!! + 9 * 3600 * 1000L
        db.insertEntryBlocking(Action.CLOCK_IN, base)
        db.insertEntryBlocking(Action.CLOCK_OUT, base + 8 * 3600 * 1000L)
        db.insertEntryBlocking(Action.ONCL, base + 1000L)

        val start = parseDateToMillis("2026-07-01")!!
        val end = start + 24 * 3600 * 1000L

        val deleted = runBlocking { db.deleteEntriesInRange(start, end) }
        assertEquals(3L, deleted)
    }

    @Test
    fun bulkDeleteEmptyRangeReturnsZero() {
        val base = parseDateToMillis("2026-07-01")!! + 9 * 3600 * 1000L
        db.insertEntryBlocking(Action.CLOCK_IN, base)

        // Delete a range with no entries
        val start = parseDateToMillis("2026-08-01")!!
        val end = start + 31 * 24 * 3600 * 1000L

        val deleted = runBlocking { db.deleteEntriesInRange(start, end) }
        assertEquals(0L, deleted)

        // Original entry still exists
        assertEquals(1, db.getEntriesInRangeBlocking(0, Long.MAX_VALUE).size)
    }

    @Test
    fun countEntriesInRangeReturnsCorrectCount() {
        val base = parseDateToMillis("2026-07-01")!! + 9 * 3600 * 1000L
        db.insertEntryBlocking(Action.CLOCK_IN, base)
        db.insertEntryBlocking(Action.CLOCK_OUT, base + 8 * 3600 * 1000L)
        db.insertEntryBlocking(Action.CLOCK_IN, base + 24 * 3600 * 1000L) // Jul 2

        val start = parseDateToMillis("2026-07-01")!!
        val end = start + 24 * 3600 * 1000L

        val count = runBlocking { db.countEntriesInRange(start, end) }
        assertEquals(2L, count)
    }

    @Test
    fun bulkDeleteUpdatesViewModelReactively() = runTest {
        // Use a year that is definitely not today to avoid interference
        val testYear = 2026
        val base = parseDateToMillis("$testYear-07-01")!! + 9 * 3600 * 1000L
        
        viewModel.setSelectedYear(testYear)
        db.insertEntryBlocking(Action.CLOCK_IN, base)
        db.insertEntryBlocking(Action.CLOCK_OUT, base + 8 * 3600 * 1000L)
        
        assertEquals(2, viewModel.entries.value.size)

        val start = parseDateToMillis("$testYear-07-01")!!
        val end = start + 24 * 3600 * 1000L
        db.deleteEntriesInRange(start, end)
        
        assertEquals(0, viewModel.entries.value.size)
    }

    @Test
    fun stateTransitionClockingBlocked() = runTest {
        val mon = parseDateToMillis("2026-07-06")!! + 10 * 3600 * 1000L
        // Clock-in
        viewModel.insertEntry(Action.CLOCK_IN, mon)
        assertEquals(1, viewModel.entries.value.size)

        // Second Clock-in blocked (even with other actions in between)
        viewModel.insertEntry(Action.ILL, mon + 1000L)
        viewModel.insertEntry(Action.CLOCK_IN, mon + 2000L)
        assertEquals(2, viewModel.entries.value.size) // Only Clock-in and ILL
        assertEquals(Action.ILL, viewModel.lastAction.value)

        // Clock-out allowed
        viewModel.insertEntry(Action.CLOCK_OUT, mon + 3000L)
        assertEquals(3, viewModel.entries.value.size)
        assertEquals(Action.CLOCK_OUT, viewModel.lastAction.value)

        // Clock-out again blocked
        viewModel.insertEntry(Action.CLOCK_OUT, mon + 4000L)
        assertEquals(3, viewModel.entries.value.size)
    }

    @Test
    fun stateTransitionTravelBlocked() = runTest {
        val now = currentTimeMillis()
        viewModel.insertEntry(Action.TRAV_IN, now)
        
        // Second TRAV_IN blocked
        viewModel.insertEntry(Action.TRAV_IN, now + 1000L)
        assertEquals(1, viewModel.entries.value.size)

        // TRAV_OUT allowed
        viewModel.insertEntry(Action.TRAV_OUT, now + 2000L)
        assertEquals(2, viewModel.entries.value.size)
        
        // TRAV_OUT again blocked
        viewModel.insertEntry(Action.TRAV_OUT, now + 3000L)
        assertEquals(2, viewModel.entries.value.size)
    }

    @Test
    fun insertToggleClock() = runTest {
        val mon = parseDateToMillis("2026-07-06")!! + 10 * 3600 * 1000L
        // Toggle when empty -> IN
        viewModel.insertEntry(Action.CLOCK_TOGGLE, mon)
        assertEquals(Action.CLOCK_IN, viewModel.lastCheckAction.value)

        // Toggle when IN -> OUT
        viewModel.insertEntry(Action.CLOCK_TOGGLE, mon + 1000L)
        assertEquals(Action.CLOCK_OUT, viewModel.lastCheckAction.value)

        // Toggle when OUT -> IN
        viewModel.insertEntry(Action.CLOCK_TOGGLE, mon + 2000L)
        assertEquals(Action.CLOCK_IN, viewModel.lastCheckAction.value)
    }

    @Test
    fun insertToggleTravel() = runTest {
        val mon = parseDateToMillis("2026-07-06")!! + 10 * 3600 * 1000L
        // Toggle when empty -> IN
        viewModel.insertEntry(Action.TRAV_TOGGLE, mon)
        assertEquals(Action.TRAV_IN, viewModel.lastTravelAction.value)

        // Toggle when IN -> OUT
        viewModel.insertEntry(Action.TRAV_TOGGLE, mon + 1000L)
        assertEquals(Action.TRAV_OUT, viewModel.lastTravelAction.value)
    }

    @Test
    fun toggleFilterUpdatesSelectedFilters() {
        assertTrue(viewModel.selectedFilters.value.isEmpty())

        viewModel.toggleFilter(Action.ONCL)
        assertTrue(viewModel.selectedFilters.value.contains(Action.ONCL))

        viewModel.toggleFilter(Action.ILL)
        assertTrue(viewModel.selectedFilters.value.contains(Action.ONCL))
        assertTrue(viewModel.selectedFilters.value.contains(Action.ILL))

        viewModel.toggleFilter(Action.ONCL)
        assertFalse(viewModel.selectedFilters.value.contains(Action.ONCL))
        assertTrue(viewModel.selectedFilters.value.contains(Action.ILL))

        viewModel.toggleFilter(Action.ILL)
        assertTrue(viewModel.selectedFilters.value.isEmpty())
    }

    @Test
    fun filteredWeekGroupsFiltersCorrectness() = runTest {
        val mon = parseDateToMillis("2026-07-06")!!
        val clockIn = mon + 9 * 3600 * 1000L
        val clockOut = mon + 17 * 3600 * 1000L
        val oncl = mon + 24 * 3600 * 1000L // Tuesday

        db.insertEntryBlocking(Action.CLOCK_IN, clockIn)
        db.insertEntryBlocking(Action.CLOCK_OUT, clockOut)
        db.insertEntryBlocking(Action.ONCL, oncl)

        // No filters: should show both sessions (Work and ONCL)
        assertEquals(2, viewModel.filteredWeekGroups.value.first().sessions.size)

        // Filter for ONCL
        viewModel.toggleFilter(Action.ONCL)
        val filtered = viewModel.filteredWeekGroups.value
        assertEquals(1, filtered.size)
        assertEquals(1, filtered.first().sessions.size)
        assertEquals(Action.ONCL, filtered.first().sessions.first().singleEntry?.button_id)

        // Filter for both ONCL and CLOCK_IN
        viewModel.toggleFilter(Action.CLOCK_IN)
        assertEquals(2, viewModel.filteredWeekGroups.value.first().sessions.size)
    }

    @Test
    fun filteredTotalMillisCorrectness() = runTest {
        val mon = parseDateToMillis("2026-07-06")!!
        val clockIn = mon + 9 * 3600 * 1000L
        val clockOut = mon + 17 * 3600 * 1000L // 8 hours
        val oncl = mon + 24 * 3600 * 1000L

        db.insertEntryBlocking(Action.CLOCK_IN, clockIn)
        db.insertEntryBlocking(Action.CLOCK_OUT, clockOut)
        db.insertEntryBlocking(Action.ONCL, oncl)

        // No filters: 8 hours
        assertEquals(8 * 3600 * 1000L, viewModel.filteredTotalMillis.value)

        // Filter for ONCL: 0 hours (ONCL doesn't have duration)
        viewModel.toggleFilter(Action.ONCL)
        assertEquals(0L, viewModel.filteredTotalMillis.value)

        // Add CLOCK_IN filter: 8 hours
        viewModel.toggleFilter(Action.CLOCK_IN)
        assertEquals(8 * 3600 * 1000L, viewModel.filteredTotalMillis.value)
    }

    @Test
    fun toggleFilterTravelUpdatesSelectedFilters() {
        assertTrue(viewModel.selectedFilters.value.isEmpty())

        viewModel.toggleFilter(Action.TRAV_IN)
        assertTrue(viewModel.selectedFilters.value.contains(Action.TRAV_IN))

        // Can combine with other filters
        viewModel.toggleFilter(Action.ONCL)
        assertTrue(viewModel.selectedFilters.value.contains(Action.TRAV_IN))
        assertTrue(viewModel.selectedFilters.value.contains(Action.ONCL))

        // Toggle off
        viewModel.toggleFilter(Action.TRAV_IN)
        assertFalse(viewModel.selectedFilters.value.contains(Action.TRAV_IN))
        assertTrue(viewModel.selectedFilters.value.contains(Action.ONCL))
    }

    @Test
    fun filteredWeekGroupsFiltersTravelSessions() = runTest {
        val mon = parseDateToMillis("2026-07-06")!!
        val clockIn = mon + 9 * 3600 * 1000L
        val clockOut = mon + 17 * 3600 * 1000L
        val travIn = mon + 10 * 3600 * 1000L
        val travOut = mon + 11 * 3600 * 1000L

        db.insertEntryBlocking(Action.CLOCK_IN, clockIn)
        db.insertEntryBlocking(Action.CLOCK_OUT, clockOut)
        db.insertEntryBlocking(Action.TRAV_IN, travIn)
        db.insertEntryBlocking(Action.TRAV_OUT, travOut)

        // No filters: should show both sessions (work + travel)
        val allSessions = viewModel.filteredWeekGroups.value.flatMap { it.sessions }
        assertEquals(2, allSessions.size)

        // Filter for TRAV_IN: only travel session
        viewModel.toggleFilter(Action.TRAV_IN)
        val filtered = viewModel.filteredWeekGroups.value.flatMap { it.sessions }
        assertEquals(1, filtered.size)
        assertEquals(Action.TRAV_IN, filtered.first().clockIn?.button_id)
    }

    @Test
    fun totalTravelMillisCalculatesCorrectly() = runTest {
        val wed = parseDateToMillis("2026-07-08")!!
        viewModel.setSelectedYear(2026)
        
        val clockIn = wed + 9 * 3600 * 1000L
        val clockOut = wed + 17 * 3600 * 1000L
        val travIn = wed + 10 * 3600 * 1000L
        val travOut = wed + 12 * 3600 * 1000L // 2 hours of travel

        db.insertEntryBlocking(Action.CLOCK_IN, clockIn)
        db.insertEntryBlocking(Action.CLOCK_OUT, clockOut)
        db.insertEntryBlocking(Action.TRAV_IN, travIn)
        db.insertEntryBlocking(Action.TRAV_OUT, travOut)
        
        advanceUntilIdle()

        assertEquals(2 * 3600 * 1000L, viewModel.totalTravelMillis.value, "Total travel millis should be 2 hours")
    }

    @Test
    fun filteredTotalMillisWithTravelFilter() = runTest {
        val mon = parseDateToMillis("2026-07-06")!!
        val clockIn = mon + 9 * 3600 * 1000L
        val clockOut = mon + 17 * 3600 * 1000L // 8 hours work
        val travIn = mon + 10 * 3600 * 1000L
        val travOut = mon + 12 * 3600 * 1000L // 2 hours travel

        db.insertEntryBlocking(Action.CLOCK_IN, clockIn)
        db.insertEntryBlocking(Action.CLOCK_OUT, clockOut)
        db.insertEntryBlocking(Action.TRAV_IN, travIn)
        db.insertEntryBlocking(Action.TRAV_OUT, travOut)

        // No filters: total is work + travel = 10 hours
        assertEquals(10 * 3600 * 1000L, viewModel.filteredTotalMillis.value)

        // Filter for TRAV_IN: only travel duration = 2 hours
        viewModel.toggleFilter(Action.TRAV_IN)
        assertEquals(2 * 3600 * 1000L, viewModel.filteredTotalMillis.value)
    }
}
