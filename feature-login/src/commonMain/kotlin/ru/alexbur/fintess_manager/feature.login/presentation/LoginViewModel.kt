package ru.alexbur.fintess_manager.feature.login.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import ru.alexbur.fintess_manager.feature.login.domain.interactor.LoginInteractor
import ru.alexbur.fintess_manager.feature.login.domain.models.GetOtp
import ru.alexbur.fintess_manager.network.domain.ErrorModel

internal class LoginViewModel(
    private val interactor: LoginInteractor,
    private val now: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) : ViewModel() {
    private val state = MutableStateFlow(LoginViewState())
    val viewState = state.asStateFlow()
    private val signedInChannel = Channel<Unit>(Channel.CONFLATED)
    val signedIn = signedInChannel.receiveAsFlow()
    private var timer: Job? = null
    private var resendAt = 0L
    private var expiresAt = 0L

    fun enterEmail(email: String) {
        val current = state.value
        if (current.challenge == null && !current.busy) {
            state.value = current.copy(email = email, error = null)
        }
    }

    fun enterOtp(value: String) {
        val current = state.value
        if (current.challenge != null && !current.busy && !current.expired) {
            state.value = current.copy(otp = cleanOtp(value), error = null)
        }
    }

    fun changeEmail() {
        val current = state.value
        if (current.busy || current.challenge == null) return
        timer?.cancel()
        state.value = LoginViewState(email = current.email)
    }

    fun requestCode() {
        updateTimer()
        val current = state.value
        if (!current.canRequestCode) return
        val email = current.email.trim().lowercase()
        state.value = current.copy(busy = true, error = null)
        viewModelScope.launch {
            interactor.getOtp(email)
                .onSuccess { showChallenge(email, it) }
                .onFailure { state.value = state.value.copy(busy = false, error = it.toLoginError()) }
        }
    }

    fun confirm() {
        updateTimer()
        val current = state.value
        val challenge = current.challenge ?: return
        if (!current.canConfirm) return
        state.value = current.copy(busy = true, error = null)
        viewModelScope.launch {
            interactor.login(challenge.challengeId, current.otp)
                .onSuccess { signedInChannel.trySend(Unit) }
                .onFailure {
                    val error = it.toLoginError()
                    val latest = state.value
                    state.value = latest.copy(
                        busy = false,
                        error = error,
                        expired = latest.expired || error == LoginError.Expired || error == LoginError.RateLimited,
                    )
                }
        }
    }

    private fun showChallenge(email: String, challenge: GetOtp) {
        val issuedAt = now()
        resendAt = issuedAt + challenge.resendAfter * 1_000L
        expiresAt = issuedAt + challenge.expiresIn * 1_000L
        state.value = LoginViewState(email = email, challenge = challenge)
        timer?.cancel()
        timer = viewModelScope.launch {
            do {
                updateTimer()
                if (state.value.expired && state.value.resendSeconds == 0) break
                delay(1_000)
            } while (state.value.challenge != null)
        }
    }

    private fun updateTimer() {
        val current = state.value
        if (current.challenge == null) return
        val timestamp = now()
        val remaining = ((resendAt - timestamp).coerceAtLeast(0) + 999) / 1_000
        val expired = current.expired || timestamp >= expiresAt
        state.value = current.copy(
            resendSeconds = remaining.toInt(),
            expired = expired,
            error = if (!current.expired && expired && !current.busy) LoginError.Expired else current.error,
        )
    }

    private fun Throwable.toLoginError(): LoginError = when ((this as? ErrorModel)?.code) {
        "ValidationError" -> LoginError.InvalidInput
        "INVALID_OTP" -> LoginError.InvalidCode
        "OTP_EXPIRED" -> LoginError.Expired
        "OTP_RATE_LIMIT" -> LoginError.RateLimited
        "OTP_DELIVERY_FAILED" -> LoginError.Delivery
        else -> LoginError.Connection
    }
}
