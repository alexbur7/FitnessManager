package ru.alexbur.fintess_manager.feature.login.presentation

import ru.alexbur.fintess_manager.feature.login.domain.models.GetOtp
import ru.alexbur.fintess_manager.network.domain.isLoginEmail

internal enum class LoginError { InvalidInput, InvalidCode, Expired, RateLimited, Delivery, Connection }

internal data class LoginViewState(
    val email: String = "",
    val challenge: GetOtp? = null,
    val otp: String = "",
    val waitingForReplacement: Boolean = false,
    val canReturnToCode: Boolean = false,
    val resendSeconds: Int = 0,
    val expired: Boolean = false,
    val busy: Boolean = false,
    val error: LoginError? = null,
) {
    val showCodeStep: Boolean get() = challenge != null || waitingForReplacement
    val canRequestCode: Boolean
        get() = !busy && resendSeconds == 0 && isLoginEmail(email.trim())
    val canConfirm: Boolean get() = !busy && !expired && challenge != null && otp.length == 6
}

internal fun cleanOtp(input: String): String = input.filter { it in '0'..'9' }.take(6)
