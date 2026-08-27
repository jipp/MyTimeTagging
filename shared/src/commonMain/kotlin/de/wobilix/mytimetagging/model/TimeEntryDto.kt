package de.wobilix.mytimetagging.model

import kotlinx.serialization.Serializable

@Serializable
data class TimeEntryDto(
    val timestamp: String,
    val action: String
)
