package de.wobilix.mytimetagging.model

import kotlinx.serialization.Serializable

@Serializable
data class TimeEntryDto(
    val action: String,
    val timestamp: String
)
