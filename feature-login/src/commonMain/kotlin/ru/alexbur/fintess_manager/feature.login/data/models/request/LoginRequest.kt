package ru.alexbur.fintess_manager.feature.login.data.models.request

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal class LoginRequest(
    @SerialName("challenge_id")
    val challengeId: String,
    @SerialName("otp")
    val otp: String,
)
