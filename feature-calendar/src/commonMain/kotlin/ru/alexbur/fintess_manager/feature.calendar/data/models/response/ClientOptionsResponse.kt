package ru.alexbur.fintess_manager.feature.calendar.data.models.response

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class ClientOptionsResponse(
    @SerialName("clients") val clients: List<ClientOptionResponse>,
    @SerialName("total") val total: Int,
)

@Serializable
internal data class ClientOptionResponse(
    @SerialName("relationships_id") val relationshipId: String,
    @SerialName("first_name") val firstName: String,
    @SerialName("last_name") val lastName: String,
    @SerialName("remaining_workouts") val remainingWorkouts: Int,
)
