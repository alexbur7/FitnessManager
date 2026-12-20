package ru.alexbur.fintess_manager.feature.login.domain.interactor

import ru.alexbur.fintess_manager.core.utils.safeRunCatching
import ru.alexbur.fintess_manager.feature.login.domain.repository.LoginRepository

internal class LoginInteractor(
    private val repository: LoginRepository,
) {
    suspend fun getOtp(email: String) =
        safeRunCatching {
            repository.getOtp(email)
        }

    suspend fun login(
        challengeId: String,
        otp: String,
    ) = safeRunCatching {
        repository.login(challengeId, otp)
    }
}
