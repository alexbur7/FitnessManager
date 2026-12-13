package ru.alexbur.fintess_manager.feature.clients.presentation.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.alexbur.fintess_manager.common_presentation.EventFlow
import ru.alexbur.fintess_manager.common_presentation.MutableEventFlow
import ru.alexbur.fintess_manager.common_presentation.error_handler.FitnessManagerErrorHandler
import ru.alexbur.fintess_manager.common_presentation.mvi.Navigation
import ru.alexbur.fintess_manager.common_presentation.utils.computeAvatarGradient
import ru.alexbur.fintess_manager.feature.clients.domain.interactor.ClientsInteractor
import ru.alexbur.fintess_manager.feature.clients.domain.models.Client
import ru.alexbur.fintess_manager.feature.clients.domain.models.ClientsPage
import ru.alexbur.fintess_manager.feature.clients.presentation.detail.ClientTrainingsRoute

internal class ClientsViewModel(
    private val interactor: ClientsInteractor,
    private val errorHandler: FitnessManagerErrorHandler,
) : ViewModel() {

    private val limit = 20
    private var canOpenClient = false

    private val _viewState = MutableStateFlow(
        ClientsViewState(
            clients = emptyList(),
            clientCount = 0,
            isLoading = true,
        ),
    )
    val viewState: StateFlow<ClientsViewState> = _viewState.asStateFlow()

    private val _viewEvent = MutableEventFlow()
    val viewEvent: EventFlow = _viewEvent

    private var request: Job? = null

    init {
        viewModelScope.launch { interactor.changes.collect { loadClients() } }
        loadClients()
    }

    fun search(query: String) {
        if (_viewState.value.query == query) return
        _viewState.update { it.copy(query = query, clients = emptyList(), clientCount = 0) }
        loadClients()
    }

    fun retry() {
        if (_viewState.value.isError) loadClients()
    }

    fun loadNextPage(offset: Int) {
        val state = _viewState.value
        if (state.isLoading || state.isLoadingNextPage || state.isError) return
        if (offset != state.clients.size || offset >= state.clientCount) return
        loadClients(offset)
    }

    fun onListResumed() {
        canOpenClient = true
    }

    fun onListPaused() {
        canOpenClient = false
    }

    fun onClientClicked(client: ClientItem) {
        if (!canOpenClient) return
        // Второй клик может прийти до паузы списка, пока ещё выполняется переход.
        canOpenClient = false
        val event = Navigation(ClientTrainingsRoute(relationshipId = client.id))
        if (_viewEvent.trySend(event).isFailure) canOpenClient = true
    }

    private fun loadClients(offset: Int = 0) {
        val isNextPage = offset > 0
        _viewState.update {
            if (isNextPage) it.copy(isLoadingNextPage = true, nextPageFailed = false)
            else it.copy(isLoading = true, isError = false, isLoadingNextPage = false, nextPageFailed = false)
        }
        request?.cancel()
        val query = _viewState.value.query.trim()
        request = viewModelScope.launch {
            val result = interactor.getClients(limit = limit, offset = offset, query = query)
            ensureActive()
            result
                .onSuccess { page: ClientsPage ->
                    val newItems = page.clients.map { client ->
                        client.toClientItem()
                    }
                    _viewState.update { state ->
                        state.copy(
                            clients = if (isNextPage) state.clients + newItems else newItems,
                            clientCount = page.total,
                            isLoading = false,
                            isLoadingNextPage = false,
                        )
                    }
                }
                .onFailure { error: Throwable ->
                    if (isNextPage) {
                        _viewState.update { it.copy(isLoadingNextPage = false, nextPageFailed = true) }
                        _viewEvent.send(errorHandler.handleError(error))
                    } else {
                        _viewState.update { it.copy(isLoading = false, isError = true) }
                    }
                }
        }
    }

    private fun Client.toClientItem() = ClientItem(
        id = relationshipsId,
        initials = name.split(" ").take(2).mapNotNull { it.firstOrNull()?.uppercaseChar() }
            .joinToString(""),
        name = name,
        subtitle = buildSubtitle(count = remainingWorkouts, status = workoutsStatus),
        avatarGradient = computeAvatarGradient(relationshipsId),
    )

    private fun buildSubtitle(count: Int, status: String?): String {
        val word = when {
            count % 100 in 11..14 -> "тренировок"
            count % 10 == 1 -> "тренировка"
            count % 10 in 2..4 -> "тренировки"
            else -> "тренировок"
        }
        return if (status != null) "$count $word — $status" else "$count $word осталось"
    }
}
