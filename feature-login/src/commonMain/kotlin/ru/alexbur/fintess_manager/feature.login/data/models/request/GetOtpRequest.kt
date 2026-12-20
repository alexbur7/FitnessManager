package ru.alexbur.fintess_manager.feature.login.data.models.request

import kotlinx.serialization.Serializable

@Serializable
internal class GetOtpRequest(
    val email: String,
)
