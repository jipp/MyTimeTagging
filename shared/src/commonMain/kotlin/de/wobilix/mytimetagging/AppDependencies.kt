package de.wobilix.mytimetagging

import io.ktor.client.HttpClient

class AppDependencies(
    val databaseHelper: DatabaseHelper,
    val settings: Settings
) {
    val httpClient: HttpClient by lazy {
        createPlatformHttpClient()
    }
}
