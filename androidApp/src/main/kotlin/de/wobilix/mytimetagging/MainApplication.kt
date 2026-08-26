package de.wobilix.mytimetagging

import android.app.Application
import de.wobilix.mytimetagging.di.initKoin
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

class MainApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoin {
            androidContext(this@MainApplication)
            modules(module {
                single { DriverFactory(androidContext()) }
                single { Settings(androidContext()) }
            })
        }
    }
}
