package ru.alexbur.fintess_manager.feature.login.domain.models

internal data class GetOtp(
    val challengeId: String,
    val expiresIn: Int,
    val resendAfter: Int,
)
