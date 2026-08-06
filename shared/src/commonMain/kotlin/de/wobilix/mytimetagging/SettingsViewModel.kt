package de.wobilix.mytimetagging

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode { Light, Dark, System }

enum class ExportFormat { JSON, CSV }

enum class DurationFormat { HHMM, Decimal }

class SettingsViewModel(private val settings: Settings) : ViewModel() {

    private val _themeMode = MutableStateFlow(loadThemeMode())
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _exportFolder = MutableStateFlow(settings.getString(KEY_EXPORT_FOLDER, ""))
    val exportFolder: StateFlow<String> = _exportFolder.asStateFlow()

    private val _exportFormat = MutableStateFlow(loadExportFormat())
    val exportFormat: StateFlow<ExportFormat> = _exportFormat.asStateFlow()

    private val _durationFormat = MutableStateFlow(loadDurationFormat())
    val durationFormat: StateFlow<DurationFormat> = _durationFormat.asStateFlow()

    private val _halfDayDates = MutableStateFlow(settings.getString(KEY_HALF_DAY_DATES, "12-24, 12-31"))
    val halfDayDates: StateFlow<String> = _halfDayDates.asStateFlow()

    private val _deductLunchBreak = MutableStateFlow(
        settings.getString(KEY_DEDUCT_LUNCH_BREAK, "false").toBoolean()
    )
    val deductLunchBreak: StateFlow<Boolean> = _deductLunchBreak.asStateFlow()

    fun setThemeMode(mode: ThemeMode) {
        settings.putString(KEY_THEME_MODE, mode.name)
        _themeMode.value = mode
    }

    fun setExportFolder(path: String) {
        settings.putString(KEY_EXPORT_FOLDER, path)
        _exportFolder.value = path
    }

    fun setExportFormat(format: ExportFormat) {
        settings.putString(KEY_EXPORT_FORMAT, format.name)
        _exportFormat.value = format
    }

    fun setDurationFormat(format: DurationFormat) {
        settings.putString(KEY_DURATION_FORMAT, format.name)
        _durationFormat.value = format
    }

    fun setHalfDayDates(dates: String) {
        settings.putString(KEY_HALF_DAY_DATES, dates)
        _halfDayDates.value = dates
    }

    fun setDeductLunchBreak(enabled: Boolean) {
        settings.putString(KEY_DEDUCT_LUNCH_BREAK, enabled.toString())
        _deductLunchBreak.value = enabled
    }

    private fun loadThemeMode(): ThemeMode {
        val stored = settings.getString(KEY_THEME_MODE, ThemeMode.System.name)
        return try {
            ThemeMode.valueOf(stored)
        } catch (_: IllegalArgumentException) {
            ThemeMode.System
        }
    }

    private fun loadExportFormat(): ExportFormat {
        val stored = settings.getString(KEY_EXPORT_FORMAT, ExportFormat.JSON.name)
        return try {
            ExportFormat.valueOf(stored)
        } catch (_: IllegalArgumentException) {
            ExportFormat.JSON
        }
    }

    private fun loadDurationFormat(): DurationFormat {
        val stored = settings.getString(KEY_DURATION_FORMAT, DurationFormat.HHMM.name)
        return try {
            DurationFormat.valueOf(stored)
        } catch (_: IllegalArgumentException) {
            DurationFormat.HHMM
        }
    }

    companion object {
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_EXPORT_FOLDER = "export_folder"
        private const val KEY_EXPORT_FORMAT = "export_format"
        private const val KEY_DURATION_FORMAT = "duration_format"
        private const val KEY_DEDUCT_LUNCH_BREAK = "deduct_lunch_break"
        private const val KEY_HALF_DAY_DATES = "half_day_dates"
    }
}
