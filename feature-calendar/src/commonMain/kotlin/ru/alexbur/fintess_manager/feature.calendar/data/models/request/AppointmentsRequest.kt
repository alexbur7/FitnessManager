package ru.alexbur.fintess_manager.feature.calendar.data.models.request

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class AppointmentsRequest(
    @SerialName("role") val role: String,
    @SerialName("start_date") val startDate: String,
    @SerialName("end_date") val endDate: String,
    @SerialName("time_zone") val timeZone: String,
)

@Serializable
internal data class CreateWorkoutsRequest(
    @SerialName("relationships_id") val relationshipId: String,
    @SerialName("dates") val dates: List<String>,
    @SerialName("start_time") val startTime: String,
    @SerialName("duration_minutes") val durationMinutes: Int,
    @SerialName("time_zone") val timeZone: String,
    @SerialName("title") val title: String,
)
