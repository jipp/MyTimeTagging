package de.wobilix.mytimetagging.di

import de.wobilix.mytimetagging.*
import kotlinx.serialization.json.Json
import org.koin.core.context.startKoin
import org.koin.dsl.KoinAppDeclaration
import org.koin.dsl.module

fun initKoin(appDeclaration: KoinAppDeclaration = {}) =
    startKoin {
        appDeclaration()
        modules(commonModule)
    }



val commonModule = module {
    single { 
        Json { 
            ignoreUnknownKeys = true 
            isLenient = true
            coerceInputValues = true
            prettyPrint = false // Optimization for memory/speed
        } 
    }
    single { createPlatformHttpClient() }
    single { DatabaseHelper(get<DriverFactory>().createDriver(), get<Json>()) }
    
    factory { TimeTaggingViewModel(get(), get()) }
    factory { SettingsViewModel(get()) }
    factory { AppViewModel() }
    
    single<FeedbackRepository> { GitHubFeedbackRepository(get()) }
    factory { FeedbackViewModel(get()) }
}
