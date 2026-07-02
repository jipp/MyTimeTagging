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
}
