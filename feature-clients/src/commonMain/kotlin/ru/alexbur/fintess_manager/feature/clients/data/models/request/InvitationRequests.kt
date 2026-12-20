package ru.alexbur.fintess_manager.feature.clients.data.models.request

import kotlinx.serialization.Serializable

@Serializable
internal data object CreateInvitationRequest

@Serializable
internal data class InvitationCodeRequest(
    val code: String,
)
