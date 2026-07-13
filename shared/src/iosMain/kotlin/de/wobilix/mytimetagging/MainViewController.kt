package de.wobilix.mytimetagging

import androidx.compose.runtime.remember
import androidx.compose.ui.window.ComposeUIViewController

fun MainViewController() = ComposeUIViewController {
    val deps = remember {
        AppDependencies(
            databaseHelper = DatabaseHelper(DriverFactory()),
            settings = Settings()
        )
    }
    App(deps)
}
