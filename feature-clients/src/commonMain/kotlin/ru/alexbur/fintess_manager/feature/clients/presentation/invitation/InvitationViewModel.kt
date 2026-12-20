package ru.alexbur.fintess_manager.feature.clients.presentation.invitation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.todayIn
import ru.alexbur.fintess_manager.common_presentation.EventFlow
import ru.alexbur.fintess_manager.common_presentation.MutableEventFlow
import ru.alexbur.fintess_manager.common_presentation.error_handler.FitnessManagerErrorHandler
import ru.alexbur.fintess_manager.common_presentation.mvi.ShowSnackBar
import ru.alexbur.fintess_manager.common_presentation.mvi.ViewEvent
import ru.alexbur.fintess_manager.feature.clients.domain.interactor.RelationshipsInteractor
import ru.alexbur.fintess_manager.feature.clients.domain.models.Invitation
import ru.alexbur.fintess_manager.feature.clients.presentation.detail.countText
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

internal sealed interface InvitationState {
    data object Hidden : InvitationState

    data class Invite(
        val code: String? = null,
        val validity: String = "",
        val expired: Boolean = false,
        val loading: Boolean = false,
        val error: String? = null,
    ) : InvitationState

    data class Connect(
        val input: String = "",
        val trainer: String? = null,
        val description: String = "",
        val searching: Boolean = false,
        val confirming: Boolean = false,
        val error: String? = null,
    ) : InvitationState
}

internal data object Connected : ViewEvent()

internal class InvitationViewModel(
    private val interactor: RelationshipsInteractor,
    private val errorHandler: FitnessManagerErrorHandler,
    private val timeZone: TimeZone = TimeZone.currentSystemDefault(),
) : ViewModel() {
    private val state = MutableStateFlow<InvitationState>(InvitationState.Hidden)
    val viewState = state.asStateFlow()
    private val events = MutableEventFlow()
    val viewEvent: EventFlow = events

    private var request: Job? = null
    private var creationKey: String? = null
    private var pendingConnection: PendingConnection? = null

    private data class PendingConnection(
        val code: String,
        val key: String,
    )

    fun close() {
        request?.cancel()
        state.value = InvitationState.Hidden
    }

    fun showInvite() {
        request?.cancel()
        state.value = InvitationState.Invite(loading = true)
        request =
            viewModelScope.launch {
                val result = interactor.current()
                ensureActive()
                result
                    .onSuccess { invitation ->
                        state.value = invitation?.toState() ?: InvitationState.Invite()
                    }.onFailure { state.value = InvitationState.Invite(error = message(it)) }
            }
    }

    fun renew() {
        val current = state.value as? InvitationState.Invite ?: return
        if (current.loading) return
        val key = creationKey ?: newKey().also { creationKey = it }
        state.value = current.copy(loading = true, error = null)
        request =
            viewModelScope.launch {
                val result = interactor.renew(key)
                ensureActive()
                result
                    .onSuccess {
                        creationKey = null
                        state.value = it.toState()
                    }.onFailure {
                        state.value = current.copy(error = message(it))
                    }
            }
    }

    fun retryInvite() {
        if (creationKey == null) showInvite() else renew()
    }

    fun showConnect() {
        request?.cancel()
        state.value = InvitationState.Connect()
    }

    fun edit(input: String) {
        val current = state.value as? InvitationState.Connect ?: return
        if (current.confirming) return
        request?.cancel()
        val code = input.trim().uppercase()
        val next = InvitationState.Connect(input = code)
        if (code.length < 7) {
            state.value = next
            return
        }
        state.value = next.copy(searching = true)
        request =
            viewModelScope.launch {
                val result = interactor.find(code)
                ensureActive()
                result
                    .onSuccess { trainer ->
                        val experience = countText(trainer.experienceYears, "год", "года", "лет")
                        state.value =
                            next.copy(
                                trainer = trainer.name,
                                description = "${trainer.specialty} — $experience",
                            )
                    }.onFailure { state.value = next.copy(error = message(it)) }
            }
    }

    fun confirm() {
        val current = state.value as? InvitationState.Connect ?: return
        if (current.trainer == null || current.confirming) return
        val code = current.input
        val pending =
            pendingConnection?.takeIf { it.code == code }
                ?: PendingConnection(code, newKey()).also { pendingConnection = it }
        state.value = current.copy(confirming = true, error = null)
        request =
            viewModelScope.launch {
                val result = interactor.connect(code, pending.key)
                ensureActive()
                result
                    .onSuccess {
                        pendingConnection = null
                        state.value = InvitationState.Hidden
                        events.trySend(Connected)
                    }.onFailure {
                        state.value = current.copy(error = message(it))
                    }
            }
    }

    private fun Invitation.toState(): InvitationState.Invite {
        val days = Clock.System.todayIn(timeZone).daysUntil(expiresOn)
        val validity =
            when {
                days < 0 -> "Срок действия истёк"
                days == 0 -> "Действителен до конца дня"
                else -> "Действителен " + countText(days + 1, "день", "дня", "дней")
            }
        return InvitationState.Invite(code, validity, days < 0)
    }

    private fun message(cause: Throwable) =
        (errorHandler.handleError(cause) as? ShowSnackBar)?.settings?.message ?: "Не удалось выполнить запрос"

    @OptIn(ExperimentalUuidApi::class)
    private fun newKey() = Uuid.random().toString()
}
