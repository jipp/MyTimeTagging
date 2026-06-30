package de.wobilix.mytimetagging

import androidx.compose.ui.window.ComposeUIViewController

fun MainViewController() = ComposeUIViewController {
    val deps = AppDependencies(
        databaseHelper = DatabaseHelper(DriverFactory()),
        settings = Settings()
    )
    App(deps)
}
