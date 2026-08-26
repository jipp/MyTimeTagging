package de.wobilix.mytimetagging.di

import de.wobilix.mytimetagging.*
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.dsl.KoinAppDeclaration
import org.koin.dsl.module

fun initKoin(appDeclaration: KoinAppDeclaration = {}) =
    startKoin {
        appDeclaration()
        modules(commonModule)
    }

// Called by iOS and Desktop
fun initKoin() = initKoin {}

val commonModule = module {
    single { createPlatformHttpClient() }
    single { DatabaseHelper(get()) }
    
    factory { TimeTaggingViewModel(get(), get()) }
    factory { SettingsViewModel(get()) }
    factory { AppViewModel() }
    
    single<FeedbackRepository> { GitHubFeedbackRepository(get()) }
    factory { FeedbackViewModel(get()) }
}
