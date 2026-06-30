package de.wobilix.mytimetagging

/**
 * Simple dependency container — holds app-wide singletons.
 * Created once per platform entry point and passed to App().
 */
class AppDependencies(
    val databaseHelper: DatabaseHelper,
    val settings: Settings
)
