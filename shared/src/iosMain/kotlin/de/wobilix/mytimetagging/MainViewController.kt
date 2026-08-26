package de.wobilix.mytimetagging

import androidx.compose.ui.window.ComposeUIViewController
import de.wobilix.mytimetagging.di.initKoin
import org.koin.dsl.module

fun mainViewController() = ComposeUIViewController {
    KoinHelper.doInit()
    App()
}
