package de.wobilix.mytimetagging

import de.wobilix.mytimetagging.di.initKoin
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.koin.mp.KoinPlatformTools
import org.koin.dsl.module

class KoinHelper : KoinComponent {
    val databaseHelper: DatabaseHelper by inject()
    val settings: Settings by inject()

    companion object {
        /**
         * Idempotent, thread-safe Koin initialization for iOS.
         *
         * Guards on Koin's actual global state ([KoinPlatformTools.defaultContext().getOrNull()]) instead of a
         * per-thread boolean. This makes it safe to call from either entry point
         * (the SwiftUI app lifecycle in `iOSApp.init()` or the App Intents path in
         * `TimeTaggingIntents.swift`) on any thread, without risking a double
         * `startKoin` (which throws) or a "Koin not started yet" race.
         */
        fun doInit() {
            if (KoinPlatformTools.defaultContext().getOrNull() == null) {
                initKoin {
                    modules(module {
                        single { DriverFactory() }
                        single { Settings() }
                    })
                }
            }
        }
    }
}
