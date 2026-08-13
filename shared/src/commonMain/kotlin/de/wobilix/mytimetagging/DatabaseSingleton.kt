package de.wobilix.mytimetagging

/**
 * Shared singleton for app dependencies to ensure all parts of the app (UI, shortcuts, etc.)
 * use the same database connection and receive reactive updates.
 */
object DatabaseSingleton {
    private var deps: AppDependencies? = null

    /**
     * Initializes the singleton with the provided platform-specific dependencies.
     * This method must be called exactly once on each platform's entry point
     * (e.g., MainActivity.onCreate on Android, MainViewController on iOS, main() on Desktop).
     * Subsequent calls are ignored to maintain the singleton's integrity.
     *
     * @param driverFactory The platform-specific SQLDelight driver factory.
     * @param settings The platform-specific settings implementation.
     */
    fun doInit(driverFactory: DriverFactory, settings: Settings) {
        if (deps == null) {
            deps = AppDependencies(
                databaseHelper = DatabaseHelper(driverFactory),
                settings = settings
            )
        }
    }

    val instance: AppDependencies
        get() = deps ?: throw IllegalStateException("DatabaseSingleton not initialized. Call init() first.")
    
    val isInitialized: Boolean get() = deps != null
}
