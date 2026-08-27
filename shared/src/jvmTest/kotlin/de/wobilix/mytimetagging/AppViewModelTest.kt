package de.wobilix.mytimetagging

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModelTest {

    private lateinit var viewModel: AppViewModel

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        viewModel = AppViewModel()
    }

    @AfterTest
    fun teardown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialState() {
        assertFalse(viewModel.showSettingsDialog.value)
        assertFalse(viewModel.showInfoDialog.value)
        assertFalse(viewModel.showBulkDeleteDialog.value)
        assertFalse(viewModel.isExpanded.value)
        assertNull(viewModel.snackbarMessage.value)
    }

    @Test
    fun expandedStateUpdates() {
        assertFalse(viewModel.isExpanded.value)
        viewModel.setExpanded(true)
        assertTrue(viewModel.isExpanded.value)
        viewModel.setExpanded(false)
        assertFalse(viewModel.isExpanded.value)
    }

    @Test
    fun dialogStateTransitions() {
        assertFalse(viewModel.showSettingsDialog.value)
        viewModel.setShowSettingsDialog(true)
        assertTrue(viewModel.showSettingsDialog.value)
        viewModel.setShowSettingsDialog(false)
        assertFalse(viewModel.showSettingsDialog.value)
    }

    @Test
    fun snackbarMessageFlow() {
        assertNull(viewModel.snackbarMessage.value)
        viewModel.setSnackbarMessage("Test Message")
        assertEquals("Test Message", viewModel.snackbarMessage.value)
        viewModel.setSnackbarMessage(null)
        assertNull(viewModel.snackbarMessage.value)
    }
}
