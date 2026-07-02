package de.wobilix.mytimetagging

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode { Light, Dark, System }

class SettingsViewModel(private val settings: Settings) : ViewModel() {

    private val _themeMode = MutableStateFlow(loadThemeMode())
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    fun setThemeMode(mode: ThemeMode) {
        settings.putString(KEY_THEME_MODE, mode.name)
        _themeMode.value = mode
    }

    private fun loadThemeMode(): ThemeMode {
        val stored = settings.getString(KEY_THEME_MODE, ThemeMode.System.name)
        return try {
            ThemeMode.valueOf(stored)
        } catch (_: IllegalArgumentException) {
            ThemeMode.System
        }
    }

    companion object {
        private const val KEY_THEME_MODE = "theme_mode"
    }
}
