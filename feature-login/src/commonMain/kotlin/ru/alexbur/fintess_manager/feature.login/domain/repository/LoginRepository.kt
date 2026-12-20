package ru.alexbur.fintess_manager.feature.login.domain.repository

import ru.alexbur.fintess_manager.feature.login.domain.models.GetOtp
import ru.alexbur.fintess_manager.feature.login.domain.models.Login

internal interface LoginRepository {
    suspend fun getOtp(email: String): GetOtp

    suspend fun login(
        challengeId: String,
        otp: String,
    ): Login
}
