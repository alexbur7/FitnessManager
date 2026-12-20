package ru.alexbur.fintess_manager.feature.clients.data.models.response

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class InvitationResponse(
    val invitation: InvitationCodeResponse?,
)

@Serializable
internal data class InvitationCodeResponse(
    val code: String,
    @SerialName("expires_on") val expiresOn: String,
)

@Serializable
internal data class TrainerPreviewResponse(
    @SerialName("first_name") val firstName: String,
    @SerialName("last_name") val lastName: String,
    val specialty: String,
    @SerialName("experience_years") val experienceYears: Int,
)

@Serializable
internal data class ConnectionResponse(
    @SerialName("relationships_id") val relationshipId: String,
)
