package de.wobilix.mytimetagging

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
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
        assertEquals(0L, viewModel.startDateMillis.value)
        // init{} calls refreshEntries which runs on viewModelScope
        // With UnconfinedTestDispatcher + Dispatchers.IO the actual DB call runs on IO
        // but state update should happen. If entries is empty that's fine (no entries in DB)
        assertTrue(viewModel.entries.value.isEmpty())
        assertNull(viewModel.lastAction.value)
    }

    @Test
    fun insertAndQueryBlocking() {
        // Test the blocking path directly (simulates shortcut behavior)
        db.insertEntryBlocking(Action.CHECK_IN, 1000L)
        db.insertEntryBlocking(Action.CHECK_OUT, 2000L)

        val entries = db.getEntriesInRangeBlocking(0L, Long.MAX_VALUE / 2)
        assertEquals(2, entries.size)
    }

    @Test
    fun setDateRangePersists() {
        viewModel.setStartDate(5000L)
        viewModel.setEndDate(8000L)

        assertEquals(5000L, viewModel.startDateMillis.value)
        assertEquals(8000L, viewModel.endDateMillis.value)
        assertEquals(5000L, settings.getLong("start_date_millis", 0L))
        assertEquals(8000L, settings.getLong("end_date_millis", 0L))
    }

    @Test
    fun entriesFilteredByDateRange() {
        db.insertEntryBlocking(Action.CHECK_IN, 1000L)
        db.insertEntryBlocking(Action.CHECK_OUT, 2000L)
        db.insertEntryBlocking(Action.CHECK_IN, 50000L)

        // Only return entries in 0..3000
        val inRange = db.getEntriesInRangeBlocking(0L, 3000L)
        assertEquals(2, inRange.size)

        // All entries in wide range
        val all = db.getEntriesInRangeBlocking(0L, Long.MAX_VALUE / 2)
        assertEquals(3, all.size)
    }

    @Test
    fun getEntriesForExport() {
        db.insertEntryBlocking(Action.CHECK_IN, 1000L)
        db.insertEntryBlocking(Action.CHECK_OUT, 2000L)

        // After refresh, getEntriesForExport should return current entries
        viewModel.refreshEntries()
        // Give it a moment for the coroutine to complete
        Thread.sleep(200)

        val exported = viewModel.getEntriesForExport()
        assertEquals(2, exported.size)
    }

    @Test
    fun getEntriesForRangeReturnsCorrectSubset() {
        db.insertEntryBlocking(Action.CHECK_IN, 1000L)
        db.insertEntryBlocking(Action.CHECK_OUT, 2000L)
        db.insertEntryBlocking(Action.CHECK_IN, 5000L)
        db.insertEntryBlocking(Action.CHECK_OUT, 6000L)

        // Only entries in 4000..7000
        val rangeEntries = db.getEntriesInRangeBlocking(4000L, 7000L)
        assertEquals(2, rangeEntries.size)
        assertTrue(rangeEntries.all { it.timestamp in 4000L..7000L })
    }

    @Test
    fun getEntriesForRangeEmptyWhenNoneMatch() {
        db.insertEntryBlocking(Action.CHECK_IN, 1000L)
        db.insertEntryBlocking(Action.CHECK_OUT, 2000L)

        val rangeEntries = db.getEntriesInRangeBlocking(5000L, 6000L)
        assertTrue(rangeEntries.isEmpty())
    }

    @Test
    fun getEntriesForRangeIndependentOfViewModelDateRange() {
        // ViewModel range is 0..MAX/2, but getEntriesForRange uses its own range
        db.insertEntryBlocking(Action.CHECK_IN, 1000L)
        db.insertEntryBlocking(Action.CHECK_OUT, 2000L)
        db.insertEntryBlocking(Action.CHECK_IN, 100000L)

        // ViewModel has all 3 entries loaded
        viewModel.refreshEntries()
        Thread.sleep(200)
        assertEquals(3, viewModel.getEntriesForExport().size)

        // But a narrower range query returns only matching entries
        val narrow = db.getEntriesInRangeBlocking(500L, 2500L)
        assertEquals(2, narrow.size)
    }
}
