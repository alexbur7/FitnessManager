package ru.alexbur.fintess_manager.feature.clients.data.models.response

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class TrainersResponse(
    val trainers: List<TrainerResponse>,
    val total: Int,
)

@Serializable
internal data class TrainerResponse(
    @SerialName("relationships_id") val relationshipId: String,
    @SerialName("first_name") val firstName: String,
    @SerialName("last_name") val lastName: String,
    @SerialName("total_workouts") val totalWorkouts: Int,
)

@Serializable
internal data class TrainerDetailResponse(
    @SerialName("relationships_id") val relationshipId: String,
    @SerialName("first_name") val firstName: String,
    @SerialName("last_name") val lastName: String,
    @SerialName("total_workouts") val totalWorkouts: Int,
    @SerialName("trainer_since") val since: String,
    @SerialName("remaining_workouts") val remainingWorkouts: Int,
    @SerialName("workouts_status") val workoutsStatus: String? = null,
)
