package de.wobilix.mytimetagging

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class AppViewModel : ViewModel() {

    private val _currentScreen = MutableStateFlow(Screen.DataInput)
    val currentScreen: StateFlow<Screen> = _currentScreen.asStateFlow()

    private val _showSettingsDialog = MutableStateFlow(value = false)
    val showSettingsDialog: StateFlow<Boolean> = _showSettingsDialog.asStateFlow()

    private val _showInfoDialog = MutableStateFlow(value = false)
    val showInfoDialog: StateFlow<Boolean> = _showInfoDialog.asStateFlow()

    private val _showBulkDeleteDialog = MutableStateFlow(value = false)
    val showBulkDeleteDialog: StateFlow<Boolean> = _showBulkDeleteDialog.asStateFlow()

    private val _isExpanded = MutableStateFlow(value = false)
    val isExpanded: StateFlow<Boolean> = _isExpanded.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    val shouldShowSupportingPane: StateFlow<Boolean> = combine(
        currentScreen,
        isExpanded,
    ) { screen, expanded ->
        (expanded && (screen == Screen.ShowData || screen == Screen.Statistics))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = false
    )

    fun navigateTo(screen: Screen) {
        _currentScreen.value = screen
    }

    fun setShowSettingsDialog(show: Boolean) {
        _showSettingsDialog.value = show
    }

    fun setShowInfoDialog(show: Boolean) {
        _showInfoDialog.value = show
    }

    fun setShowBulkDeleteDialog(show: Boolean) {
        _showBulkDeleteDialog.value = show
    }

    fun setExpanded(expanded: Boolean) {
        _isExpanded.value = expanded
    }

    fun setSnackbarMessage(message: String?) {
        _snackbarMessage.value = message
    }
}
