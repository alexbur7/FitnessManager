package ru.alexbur.fintess_manager.feature.calendar.data.models.response

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class AppointmentResponse(
    @SerialName("id") val id: Long,
    @SerialName("relationships_id") val relationshipId: String,
    @SerialName("date") val date: String,
    @SerialName("time") val time: String,
    @SerialName("duration") val endTime: String,
    @SerialName("title") val title: String,
    @SerialName("client_name") val clientName: String,
    @SerialName("trainer_name") val trainerName: String,
    @SerialName("status") val status: String,
)

@Serializable
internal data class CreatedWorkoutsResponse(
    @SerialName("appointment_ids") val appointmentIds: List<Long>,
    @SerialName("relationships_id") val relationshipId: String,
    @SerialName("dates") val dates: List<String>,
)
