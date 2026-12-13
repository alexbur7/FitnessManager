package ru.alexbur.fintess_manager.feature.clients.presentation.invitation

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toLocalDateTime
import ru.alexbur.fintess_manager.common_presentation.EventFlow
import ru.alexbur.fintess_manager.common_presentation.MutableEventFlow
import ru.alexbur.fintess_manager.common_presentation.error_handler.FitnessManagerErrorHandler
import ru.alexbur.fintess_manager.common_presentation.mvi.ShowSnackBar
import ru.alexbur.fintess_manager.common_presentation.mvi.ViewEvent
import ru.alexbur.fintess_manager.feature.clients.domain.interactor.RelationshipsInteractor
import ru.alexbur.fintess_manager.feature.clients.presentation.detail.countText

internal sealed interface InvitationState {
    data object Hidden : InvitationState
    data class Invite(val code: String, val validity: String, val expired: Boolean) : InvitationState
    data class Connect(
        val input: String = "",
        val trainer: String? = null,
        val error: String? = null,
    ) : InvitationState
}

internal data object Connected : ViewEvent()

internal class InvitationViewModel(
    private val interactor: RelationshipsInteractor,
    private val errorHandler: FitnessManagerErrorHandler,
) : ViewModel() {
    private val state = MutableStateFlow<InvitationState>(InvitationState.Hidden)
    val viewState = state.asStateFlow()
    private val events = MutableEventFlow()
    val viewEvent: EventFlow = events

    fun close() {
        state.value = InvitationState.Hidden
    }

    fun showInvite() {
        val invitation = interactor.invitation.value
        val today = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
        val days = today.daysUntil(LocalDate.parse(invitation.expiresIso))
        val validity = when {
            days < 0 -> "Срок действия истёк"
            days == 0 -> "Действителен до конца дня"
            else -> "Действителен " + countText(days + 1, "день", "дня", "дней")
        }
        state.value = InvitationState.Invite(invitation.code, validity, days < 0)
    }

    fun renew() {
        interactor.renew()
            .onSuccess { showInvite() }
            .onFailure { events.trySend(errorHandler.handleError(it)) }
    }

    fun showConnect() {
        state.value = InvitationState.Connect()
    }

    fun edit(input: String) {
        val code = input.trim().uppercase()
        state.value = InvitationState.Connect(code)
        if (code.length < 7) return
        interactor.find(code)
            .onSuccess { state.value = InvitationState.Connect(code, trainer = it) }
            .onFailure { showError(code, it) }
    }

    fun confirm() {
        val current = state.value as? InvitationState.Connect ?: return
        if (current.trainer == null) return
        interactor.connect(current.input)
            .onSuccess {
                close()
                events.trySend(Connected)
            }
            .onFailure { showError(current.input, it) }
    }

    private fun showError(code: String, cause: Throwable) {
        val error = errorHandler.handleError(cause) as? ShowSnackBar
        state.value = InvitationState.Connect(code, error = error?.settings?.message ?: "Проверьте код")
    }
}
