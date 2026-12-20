package ru.alexbur.fintess_manager.feature.calendar.domain.models

internal data class ClientOption(
    val relationshipId: String,
    val name: String,
    val remainingWorkouts: Int,
)

internal data class ClientOptionsPage(
    val clients: List<ClientOption>,
    val total: Int,
)
