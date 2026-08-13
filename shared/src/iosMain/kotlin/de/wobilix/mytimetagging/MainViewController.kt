package de.wobilix.mytimetagging

import androidx.compose.runtime.remember
import androidx.compose.ui.window.ComposeUIViewController

fun mainViewController() = ComposeUIViewController {
    val deps = remember {
        DatabaseSingleton.doInit(DriverFactory(), Settings())
        DatabaseSingleton.instance
    }
    App(deps)
}
