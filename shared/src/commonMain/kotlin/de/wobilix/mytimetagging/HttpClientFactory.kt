package de.wobilix.mytimetagging

import io.ktor.client.HttpClient

/**
 * Creates the platform HTTP client used for outbound requests (currently only the GitHub
 * feedback API at https://api.github.com).
 *
 * Transport security note: cleartext (HTTP) traffic is only explicitly blocked on Android via
 * `network_security_config.xml` (`cleartextTrafficPermitted="false"`). On JVM (CIO) and iOS
 * (Darwin) there is no equivalent config here — those platforms rely on the fact that all
 * request URLs in this app are hardcoded `https://` endpoints. If a non-HTTPS or
 * caller-supplied URL is ever introduced, add explicit cleartext enforcement for those engines.
 */
expect fun createPlatformHttpClient(): HttpClient
