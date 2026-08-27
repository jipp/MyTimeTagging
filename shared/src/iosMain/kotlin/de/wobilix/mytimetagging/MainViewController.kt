package de.wobilix.mytimetagging

import androidx.compose.ui.window.ComposeUIViewController

fun mainViewController() = ComposeUIViewController {
    KoinHelper.doInit()
    App()
}
