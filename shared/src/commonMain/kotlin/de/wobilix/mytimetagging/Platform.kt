package de.wobilix.mytimetagging

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform

expect fun currentTimeMillis(): Long

expect fun startOfTodayMillis(): Long

expect fun formatTimestamp(millis: Long): String

expect fun formatDate(millis: Long): String

expect fun parseTimestamp(formatted: String): Long?

expect fun saveFileWithPicker(defaultFileName: String, content: String, onResult: (String?) -> Unit)