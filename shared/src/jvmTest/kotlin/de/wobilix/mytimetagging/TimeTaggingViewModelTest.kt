package de.wobilix.mytimetagging

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.delay
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class TimeTaggingViewModelTest {

    private lateinit var db: DatabaseHelper
    private lateinit var settings: Settings
    private lateinit var viewModel: TimeTaggingViewModel

    @BeforeTest
    fun setup() {
        // UnconfinedTestDispatcher makes viewModelScope.launch execute eagerly
        Dispatchers.setMain(UnconfinedTestDispatcher())
        db = createTestDatabaseHelper()
        settings = createTestSettings()
        // Use a very wide range so currentTimeMillis() entries fall within it
        settings.putLong("start_date_millis", 0L)
        settings.putLong("end_date_millis", Long.MAX_VALUE / 2)
        viewModel = TimeTaggingViewModel(db, settings)
    }

    @AfterTest
    fun teardown() {
        try {
            Dispatchers.resetMain()
        } catch (_: IllegalStateException) {
            // Ignore concurrent reset errors in tests
        }
    }

    @Test
    fun initialState() {
        assertEquals(defaultStartDateMillis(), viewModel.startDateMillis.value)
        // init{} calls refreshEntries which runs on viewModelScope
        assertTrue(viewModel.entries.value.isEmpty())
        assertNull(viewModel.lastAction.value)
        assertNull(viewModel.lastCheckAction.value)
    }

    @Test
    fun insertAndQueryBlocking() {
        // Test the blocking path directly (simulates shortcut behavior)
        val ts1 = defaultStartDateMillis() + 1000L
        val ts2 = defaultStartDateMillis() + 2000L
        db.insertEntryBlocking(Action.CHECK_IN, ts1)
        db.insertEntryBlocking(Action.CHECK_OUT, ts2)

        val entries = db.getEntriesInRangeBlocking(0L, Long.MAX_VALUE / 2)
        assertEquals(2, entries.size)
    }

    @Test
    fun setDateRangePersists() {
        val start = defaultStartDateMillis() + 5000L
        val end = defaultStartDateMillis() + 8000L
        viewModel.setStartDate(start)
        viewModel.setEndDate(end)

        assertEquals(start, viewModel.startDateMillis.value)
        // End date is adjusted to end of day
        assertTrue(viewModel.endDateMillis.value >= end)
        assertEquals(start, settings.getLong("start_date_millis", 0L))
        assertEquals(viewModel.endDateMillis.value, settings.getLong("end_date_millis", 0L))
    }

    @Test
    fun entriesFilteredByDateRange() {
        val base = defaultStartDateMillis()
        db.insertEntryBlocking(Action.CHECK_IN, base + 1000L)
        db.insertEntryBlocking(Action.CHECK_OUT, base + 2000L)
        db.insertEntryBlocking(Action.CHECK_IN, base + 50000L)

        // Only return entries in base+0..base+3000
        val inRange = db.getEntriesInRangeBlocking(base, base + 3000L)
        assertEquals(2, inRange.size)

        // All entries in wide range
        val all = db.getEntriesInRangeBlocking(0L, Long.MAX_VALUE / 2)
        assertEquals(3, all.size)
    }

    @Test
    fun getEntriesForExport() {
        val base = defaultStartDateMillis()
        db.insertEntryBlocking(Action.CHECK_IN, base + 1000L)
        db.insertEntryBlocking(Action.CHECK_OUT, base + 2000L)

        // Give it a moment for the flow to emit
        Thread.sleep(200)

        val exported = viewModel.getEntriesForExport()
        assertEquals(2, exported.size)
    }

    @Test
    fun getEntriesForRangeReturnsCorrectSubset() {
        val base = defaultStartDateMillis()
        db.insertEntryBlocking(Action.CHECK_IN, base + 1000L)
        db.insertEntryBlocking(Action.CHECK_OUT, base + 2000L)
        db.insertEntryBlocking(Action.CHECK_IN, base + 5000L)
        db.insertEntryBlocking(Action.CHECK_OUT, base + 6000L)

        // Only entries in base+4000..base+7000
        val rangeEntries = db.getEntriesInRangeBlocking(base + 4000L, base + 7000L)
        assertEquals(2, rangeEntries.size)
        assertTrue(rangeEntries.all { it.timestamp in (base + 4000L)..(base + 7000L) })
    }

    @Test
    fun getEntriesForRangeEmptyWhenNoneMatch() {
        val base = defaultStartDateMillis()
        db.insertEntryBlocking(Action.CHECK_IN, base + 1000L)
        db.insertEntryBlocking(Action.CHECK_OUT, base + 2000L)

        val rangeEntries = db.getEntriesInRangeBlocking(base + 5000L, base + 6000L)
        assertTrue(rangeEntries.isEmpty())
    }

    @Test
    fun getEntriesForRangeIndependentOfViewModelDateRange() {
        val base = defaultStartDateMillis()
        // ViewModel range is 2026, but getEntriesForRange uses its own range
        db.insertEntryBlocking(Action.CHECK_IN, base + 1000L)
        db.insertEntryBlocking(Action.CHECK_OUT, base + 2000L)
        db.insertEntryBlocking(Action.CHECK_IN, base + 100000L)

        // ViewModel has all 3 entries loaded
        Thread.sleep(200)
        assertEquals(3, viewModel.getEntriesForExport().size)

        // But a narrower range query returns only matching entries
        val narrow = db.getEntriesInRangeBlocking(base + 500L, base + 2500L)
        assertEquals(2, narrow.size)
    }

    @Test
    fun lastActionShowsActualLast() {
        val base = defaultStartDateMillis()
        db.insertEntryBlocking(Action.CHECK_IN, base + 1000L)
        db.insertEntryBlocking(Action.ILL, base + 2000L)

        // Give it a moment for the flow to emit
        Thread.sleep(200)

        assertEquals(Action.ILL, viewModel.lastAction.value)
    }

    @Test
    fun lastCheckActionFiltersNonStandardActions() {
        val base = defaultStartDateMillis()
        db.insertEntryBlocking(Action.CHECK_IN, base + 1000L)
        db.insertEntryBlocking(Action.ONCL, base + 2000L)
        db.insertEntryBlocking("random", base + 3000L)

        Thread.sleep(200)

        // lastCheckAction should skip 'random' and 'ONCL' to find 'check-in'
        assertEquals(Action.CHECK_IN, viewModel.lastCheckAction.value)
    }

    @Test
    fun lastCheckActionIsNoneIfNoStandardActions() {
        val base = defaultStartDateMillis()
        db.insertEntryBlocking(Action.ONCL, base + 1000L)
        
        Thread.sleep(200)
        
        assertNull(viewModel.lastCheckAction.value)
    }

    @Test
    fun importEntriesWorks() {
        val json = """
            [
                {"action":"Check-in","timestamp":"01.07.2026, 10:00"},
                {"action":"Check-out","timestamp":"01.07.2026, 12:00"}
            ]
        """.trimIndent()
        
        runBlocking { 
            viewModel.importEntries(json, "test.json")
        }
        
        assertEquals(2, db.getEntriesInRangeBlocking(0, Long.MAX_VALUE).size)
    }

    @Test
    fun importEntriesAvoidsDuplicates() {
        // Pre-insert one entry (2026-07-01 10:00:00 local-ish depends on parseTimestamp)
        val timestamp = parseTimestamp("01.07.2026, 10:00", null, null)!!
        db.insertEntryBlocking(Action.CHECK_IN, timestamp)
        
        val json = """
            [
                {"action":"Check-in","timestamp":"01.07.2026, 10:00"},
                {"action":"Check-out","timestamp":"01.07.2026, 12:00"}
            ]
        """.trimIndent()
        
        runBlocking { 
            viewModel.importEntries(json, "test.json")
        }
        
        // Should have 1 (pre-inserted) + 1 (new unique from json) = 2 total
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
    fun onclUsedTodayTrueAfterInsert() {
        val now = currentTimeMillis()
        viewModel.insertEntry(Action.ONCL, now)
        Thread.sleep(200)

        assertTrue(viewModel.onclUsedToday.value)
    }

    @Test
    fun illUsedTodayTrueAfterInsert() {
        val now = currentTimeMillis()
        viewModel.insertEntry(Action.ILL, now)
        Thread.sleep(200)

        assertTrue(viewModel.illUsedToday.value)
    }

    @Test
    fun onclDoesNotAffectIllStatus() {
        val now = currentTimeMillis()
        viewModel.insertEntry(Action.ONCL, now)
        Thread.sleep(200)

        assertTrue(viewModel.onclUsedToday.value)
        assertFalse(viewModel.illUsedToday.value)
    }

    @Test
    fun illDoesNotAffectOnclStatus() {
        val now = currentTimeMillis()
        viewModel.insertEntry(Action.ILL, now)
        Thread.sleep(200)

        assertFalse(viewModel.onclUsedToday.value)
        assertTrue(viewModel.illUsedToday.value)
    }

    @Test
    fun onclYesterdayDoesNotDisableToday() {
        // Insert ONCL with a timestamp before today (yesterday)
        val yesterday = startOfTodayMillis() - 1000L
        db.insertEntryBlocking(Action.ONCL, yesterday)

        Thread.sleep(200)

        // Should not be flagged as used today
        assertFalse(viewModel.onclUsedToday.value)
    }

    @Test
    fun onclDoesNotAffectCheckInOutState() {
        val now = currentTimeMillis()
        viewModel.insertEntry(Action.ONCL, now)
        Thread.sleep(200)

        // lastCheckAction should still be null (ONCL is not a check action)
        assertNull(viewModel.lastCheckAction.value)
    }

    @Test
    fun illDoesNotAffectCheckInOutState() {
        val now = currentTimeMillis()
        viewModel.insertEntry(Action.ILL, now)
        Thread.sleep(200)

        assertNull(viewModel.lastCheckAction.value)
    }

    @Test
    fun onclReEnabledAfterDelete() {
        val now = currentTimeMillis()
        viewModel.insertEntry(Action.ONCL, now)
        Thread.sleep(200)
        assertTrue(viewModel.onclUsedToday.value)

        // Delete the ONCL entry
        val entries = viewModel.entries.value
        val onclEntry = entries.first { it.button_id == Action.ONCL }
        viewModel.deleteEntry(onclEntry.id)
        Thread.sleep(200)

        assertFalse(viewModel.onclUsedToday.value)
    }

    @Test
    fun weekExpansionStatePersists() {
        // Toggle expansion for a specific week in SHOW mode
        viewModel.toggleShowWeekExpansion(2025, 1)
        val showState1 = viewModel.showExpandedWeeks.value["2025-1"]
        assertNotNull(showState1)

        // Toggle expansion for a specific week in EDIT mode
        viewModel.toggleEditWeekExpansion(2025, 2)
        val editState1 = viewModel.editExpandedWeeks.value["2025-2"]
        assertNotNull(editState1)

        // Create a new ViewModel with the same settings
        val newViewModel = TimeTaggingViewModel(db, settings)
        assertEquals(showState1, newViewModel.showExpandedWeeks.value["2025-1"])
        assertEquals(editState1, newViewModel.editExpandedWeeks.value["2025-2"])
        
        // Ensure they are independent
        assertNull(newViewModel.showExpandedWeeks.value["2025-2"])
        assertNull(newViewModel.editExpandedWeeks.value["2025-1"])
    }
}
