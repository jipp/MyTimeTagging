package de.wobilix.mytimetagging

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "MyTimeTagging",
    ) {
        App()
    }
}