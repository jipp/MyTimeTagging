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
        assertEquals(Screen.DataInput, viewModel.currentScreen.value)
        assertFalse(viewModel.isExpanded.value)
        assertFalse(viewModel.shouldShowSupportingPane.value)
    }

    @Test
    fun navigationUpdatesState() {
        viewModel.navigateTo(Screen.ShowData)
        assertEquals(Screen.ShowData, viewModel.currentScreen.value)
    }

    @Test
    fun supportingPaneLogic() {
        // Not expanded, ShowData -> false
        viewModel.navigateTo(Screen.ShowData)
        viewModel.setExpanded(false)
        assertFalse(viewModel.shouldShowSupportingPane.value)

        // Expanded, DataInput -> false
        viewModel.navigateTo(Screen.DataInput)
        viewModel.setExpanded(true)
        assertFalse(viewModel.shouldShowSupportingPane.value)

        // Expanded, ShowData -> true
        viewModel.navigateTo(Screen.ShowData)
        viewModel.setExpanded(true)
        assertTrue(viewModel.shouldShowSupportingPane.value)

        // Expanded, Statistics -> true
        viewModel.navigateTo(Screen.Statistics)
        viewModel.setExpanded(true)
        assertTrue(viewModel.shouldShowSupportingPane.value)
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
