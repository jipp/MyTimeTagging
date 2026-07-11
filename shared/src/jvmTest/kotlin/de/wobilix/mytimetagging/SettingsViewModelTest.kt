package de.wobilix.mytimetagging

import kotlin.test.*

class SettingsViewModelTest {

    private lateinit var settings: Settings
    private lateinit var viewModel: SettingsViewModel

    @BeforeTest
    fun setup() {
        settings = createTestSettings()
        // Clear any previous theme value
        settings.putString("theme_mode", ThemeMode.System.name)
        viewModel = SettingsViewModel(settings)
    }

    @Test
    fun defaultThemeIsSystem() {
        assertEquals(ThemeMode.System, viewModel.themeMode.value)
    }

    @Test
    fun setThemePersists() {
        viewModel.setThemeMode(ThemeMode.Dark)
        assertEquals(ThemeMode.Dark, viewModel.themeMode.value)
        assertEquals("Dark", settings.getString("theme_mode", ""))
    }

    @Test
    fun setThemeLight() {
        viewModel.setThemeMode(ThemeMode.Light)
        assertEquals(ThemeMode.Light, viewModel.themeMode.value)
        assertEquals("Light", settings.getString("theme_mode", ""))
    }

    @Test
    fun loadsPersistedThemeOnCreation() {
        settings.putString("theme_mode", "Dark")
        val vm = SettingsViewModel(settings)
        assertEquals(ThemeMode.Dark, vm.themeMode.value)
    }

    @Test
    fun invalidPersistedValueFallsBackToSystem() {
        settings.putString("theme_mode", "invalid_value")
        val vm = SettingsViewModel(settings)
        assertEquals(ThemeMode.System, vm.themeMode.value)
    }

    @Test
    fun exportFolderPersistence() {
        val testPath = "/path/to/export"
        viewModel.setExportFolder(testPath)
        assertEquals(testPath, viewModel.exportFolder.value)
        assertEquals(testPath, settings.getString("export_folder", ""))
    }

    @Test
    fun loadsPersistedExportFolder() {
        val testPath = "/persisted/path"
        settings.putString("export_folder", testPath)
        val vm = SettingsViewModel(settings)
        assertEquals(testPath, vm.exportFolder.value)
    }

    @Test
    fun exportFormatPersistence() {
        assertEquals(ExportFormat.JSON, viewModel.exportFormat.value) // Default
        viewModel.setExportFormat(ExportFormat.CSV)
        assertEquals(ExportFormat.CSV, viewModel.exportFormat.value)
        assertEquals("CSV", settings.getString("export_format", ""))
    }

    @Test
    fun durationFormatPersistence() {
        assertEquals(DurationFormat.HHMM, viewModel.durationFormat.value) // Default
        viewModel.setDurationFormat(DurationFormat.Decimal)
        assertEquals(DurationFormat.Decimal, viewModel.durationFormat.value)
        assertEquals("Decimal", settings.getString("duration_format", ""))
    }

    @Test
    fun loadsPersistedDurationFormat() {
        settings.putString("duration_format", "Decimal")
        val vm = SettingsViewModel(settings)
        assertEquals(DurationFormat.Decimal, vm.durationFormat.value)
    }
}
