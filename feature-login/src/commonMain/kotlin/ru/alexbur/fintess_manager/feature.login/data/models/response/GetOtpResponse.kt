package ru.alexbur.fintess_manager.feature.login.data.models.response

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal class GetOtpResponse(
    @SerialName("challenge_id")
    val challengeId: String,
    @SerialName("expires_in") val expiresIn: Int,
    @SerialName("resend_after") val resendAfter: Int,
)
