package de.wobilix.mytimetagging

import io.ktor.client.HttpClient

expect fun createPlatformHttpClient(): HttpClient
