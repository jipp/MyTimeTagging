package de.wobilix.mytimetagging

import de.wobilix.mytimetagging.di.initKoin
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.koin.dsl.module
import kotlin.native.concurrent.ThreadLocal

class KoinHelper : KoinComponent {
    val databaseHelper: DatabaseHelper by inject()
    val settings: Settings by inject()

    @ThreadLocal
    companion object {
        private var isInitialized = false

        fun doInit() {
            if (!isInitialized) {
                initKoin {
                    modules(module {
                        single { DriverFactory() }
                        single { Settings() }
                    })
                }
                isInitialized = true
            }
        }
    }
}
