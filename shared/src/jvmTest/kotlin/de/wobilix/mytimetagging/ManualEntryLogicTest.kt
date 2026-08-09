package de.wobilix.mytimetagging

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class ManualEntryLogicTest {

    private lateinit var db: DatabaseHelper
    private lateinit var settings: Settings
    private lateinit var viewModel: TimeTaggingViewModel

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        db = createTestDatabaseHelper()
        settings = createTestSettings()
        viewModel = TimeTaggingViewModel(db, settings)
    }

    @AfterTest
    fun teardown() {
        Dispatchers.resetMain()
    }

    @Test
    fun manualEntry_withForceTrue_shouldAllowClockOut_evenIfNotClockedIn() {
        val mon = parseDateToMillis("2026-07-06")!! + 10 * 3600 * 1000L
        // Normally blocked, but allowed with force=true
        viewModel.insertEntry(Action.CLOCK_OUT, mon, force = true)
        Thread.sleep(200)

        val entries = viewModel.entries.value
        assertEquals(1, entries.size)
        assertEquals(Action.CLOCK_OUT, entries[0].button_id)
    }

    @Test
    fun manualEntry_withForceTrue_shouldAllowClockIn_evenIfAlreadyClockedIn() {
        val mon = parseDateToMillis("2026-07-06")!! + 10 * 3600 * 1000L
        viewModel.insertEntry(Action.CLOCK_IN, mon)
        Thread.sleep(200)
        
        // Normally blocked, but allowed with force=true
        viewModel.insertEntry(Action.CLOCK_IN, mon + 1000L, force = true)
        Thread.sleep(200)

        val entries = viewModel.entries.value
        assertEquals(2, entries.size)
        assertTrue(entries.all { it.button_id == Action.CLOCK_IN })
    }

    @Test
    fun midnightSplit_shouldBeSkipped_whenClockOutTimestampIsBeforeLastClockIn() {
        val today = currentTimeMillis()
        val yesterday = today - 24 * 3600 * 1000L

        // Clock in today
        viewModel.insertEntry(Action.CLOCK_IN, today)
        Thread.sleep(200)

        // Force Clock out yesterday (a past date relative to last check)
        // This verifies the safety guard prevents an infinite loop or incorrect splits
        viewModel.insertEntry(Action.CLOCK_OUT, yesterday, force = true)
        Thread.sleep(200)

        val entries = viewModel.entries.value
        // Should only have 2 entries (one IN today, one OUT yesterday), NO auto-generated splits
        assertEquals(2, entries.size)
    }

    @Test
    fun midnightSplit_shouldBeSkipped_whenTravelOutTimestampIsBeforeLastTravelIn() {
        val today = currentTimeMillis()
        val yesterday = today - 24 * 3600 * 1000L

        // Travel in today
        viewModel.insertEntry(Action.TRAV_IN, today)
        Thread.sleep(200)

        // Force Travel out yesterday
        viewModel.insertEntry(Action.TRAV_OUT, yesterday, force = true)
        Thread.sleep(200)

        val entries = viewModel.entries.value
        assertEquals(2, entries.size)
    }
}
