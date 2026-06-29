package de.wobilix.mytimetagging

import androidx.compose.ui.window.ComposeUIViewController

fun MainViewController() = ComposeUIViewController {
    App(DatabaseHelper(DriverFactory()))
}
