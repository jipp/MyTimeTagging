package de.wobilix.mytimetagging

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.launch
import androidx.lifecycle.viewModelScope
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class ManualEntryLogicTest {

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

        // Start collection of StateFlows so they update immediately
        viewModel.viewModelScope.launch { viewModel.entries.collect {} }
        viewModel.viewModelScope.launch { viewModel.sessions.collect {} }
    }

    @AfterTest
    fun teardown() {
        Dispatchers.resetMain()
    }

    @Test
    fun manualEntry_withForceTrue_shouldAllowClockOut_evenIfNotClockedIn() = runTest {
        val mon = parseDateToMillis("2026-07-06")!! + 10 * 3600 * 1000L
        // Normally blocked, but allowed with force=true
        viewModel.insertEntry(Action.CLOCK_OUT, mon, force = true)

        val entries = viewModel.entries.value
        assertEquals(1, entries.size)
        assertEquals(Action.CLOCK_OUT, entries[0].button_id)
    }

    @Test
    fun manualEntry_withForceTrue_shouldAllowClockIn_evenIfAlreadyClockedIn() = runTest {
        val mon = parseDateToMillis("2026-07-06")!! + 10 * 3600 * 1000L
        viewModel.insertEntry(Action.CLOCK_IN, mon)
        
        // Normally blocked, but allowed with force=true
        viewModel.insertEntry(Action.CLOCK_IN, mon + 1000L, force = true)

        val entries = viewModel.entries.value
        assertEquals(2, entries.size)
        assertTrue(entries.all { it.button_id == Action.CLOCK_IN })
    }

    @Test
    fun midnightSplit_shouldBeSkipped_whenClockOutTimestampIsBeforeLastClockIn() = runTest {
        val today = currentTimeMillis()
        val yesterday = today - 24 * 3600 * 1000L

        // Clock in today
        viewModel.insertEntry(Action.CLOCK_IN, today)

        // Force Clock out yesterday (a past date relative to last check)
        // This verifies the safety guard prevents an infinite loop or incorrect splits
        viewModel.insertEntry(Action.CLOCK_OUT, yesterday, force = true)

        val entries = viewModel.entries.value
        // Should only have 2 entries (one IN today, one OUT yesterday), NO auto-generated splits
        assertEquals(2, entries.size)
    }

    @Test
    fun manualClockOut_beforeLatestClockIn_keepsEnteredTimestamp() = runTest {
        val yesterdayOut = parseDateToMillis("2026-07-06")!! + 17 * 3600 * 1000L
        val todayIn = parseDateToMillis("2026-07-07")!! + 9 * 3600 * 1000L

        viewModel.insertEntry(Action.CLOCK_IN, todayIn)
        viewModel.insertEntry(Action.CLOCK_OUT, yesterdayOut, force = true)

        val out = viewModel.entries.value.single { it.button_id == Action.CLOCK_OUT }
        assertEquals(yesterdayOut, out.timestamp)
    }

    @Test
    fun manualTravelOut_beforeLatestTravelIn_keepsEnteredTimestamp() = runTest {
        val yesterdayOut = parseDateToMillis("2026-07-06")!! + 17 * 3600 * 1000L
        val todayIn = parseDateToMillis("2026-07-07")!! + 9 * 3600 * 1000L

        viewModel.insertEntry(Action.TRAV_IN, todayIn)
        viewModel.insertEntry(Action.TRAV_OUT, yesterdayOut, force = true)

        val out = viewModel.entries.value.single { it.button_id == Action.TRAV_OUT }
        assertEquals(yesterdayOut, out.timestamp)
    }

    @Test
    fun liveClockOut_beforeClockIn_isStillClampedForClockDrift() = runTest {
        val inTs = parseDateToMillis("2026-07-07")!! + 9 * 3600 * 1000L

        viewModel.insertEntry(Action.CLOCK_IN, inTs)
        viewModel.insertEntry(Action.CLOCK_OUT, inTs - 5000L)

        val out = viewModel.entries.value.single { it.button_id == Action.CLOCK_OUT }
        assertEquals(inTs, out.timestamp)
    }

    @Test
    fun midnightSplit_shouldBeSkipped_whenTravelOutTimestampIsBeforeLastTravelIn() = runTest {
        val today = currentTimeMillis()
        val yesterday = today - 24 * 3600 * 1000L

        // Travel in today
        viewModel.insertEntry(Action.TRAV_IN, today)

        // Force Travel out yesterday
        viewModel.insertEntry(Action.TRAV_OUT, yesterday, force = true)

        val entries = viewModel.entries.value
        assertEquals(2, entries.size)
    }
}
