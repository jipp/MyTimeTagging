package de.wobilix.mytimetagging

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform