package de.wobilix.mytimetagging

import androidx.compose.ui.window.ComposeUIViewController

/**
 * Initializes the shared Koin dependency graph.
 *
 * Call this once, early, from the iOS app entry point (`iOSApp.init()`) before any
 * Compose content is created. It is idempotent and safe to call again from other
 * entry points (e.g. App Intents).
 */
fun doInitKoin() = KoinHelper.doInit()

fun mainViewController() = ComposeUIViewController {
    // Koin is initialized at app startup (iOSApp.init()); guard here as a safety net
    // in case the view controller is created before init ran.
    KoinHelper.doInit()
    App()
}
