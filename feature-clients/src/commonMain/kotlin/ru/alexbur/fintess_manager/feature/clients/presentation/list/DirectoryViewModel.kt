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
import ru.alexbur.fintess_manager.navigation.Route

internal data class DirectoryPage(
    val rows: List<ClientItem>,
    val total: Int,
)

internal abstract class DirectoryViewModel(
    private val errorHandler: FitnessManagerErrorHandler,
    private val detailRoute: (String) -> Route,
    private val fetch: suspend (limit: Int, offset: Int, query: String) -> Result<DirectoryPage>,
) : ViewModel() {
    private val limit = 20
    private var canOpenClient = false
    private var resumedOnce = false

    private val _viewState =
        MutableStateFlow(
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
        loadClients()
    }

    fun search(query: String) {
        if (_viewState.value.query == query) return
        _viewState.update { it.copy(query = query, clients = emptyList(), clientCount = 0) }
        loadClients()
    }

    fun resetFilterAndReload() {
        if (viewState.value.query.isEmpty()) loadClients() else search("")
    }

    fun retry() {
        if (_viewState.value.isError) loadClients()
    }

    fun loadNextPage(offset: Int) {
        val state = _viewState.value
        if (request?.isActive == true || state.isLoading || state.isLoadingNextPage || state.isError) return
        if (offset != state.clients.size || offset >= state.clientCount) return
        loadClients(offset)
    }

    fun onListResumed() {
        canOpenClient = true
        if (resumedOnce && request?.isActive != true) {
            loadClients(pageSize = maxOf(limit, viewState.value.clients.size), refresh = true)
        }
        resumedOnce = true
    }

    fun onListPaused() {
        canOpenClient = false
    }

    fun onClientClicked(client: ClientItem) {
        if (!canOpenClient) return
        // Второй клик может прийти до паузы списка, пока ещё выполняется переход.
        canOpenClient = false
        val event = Navigation(detailRoute(client.id))
        if (_viewEvent.trySend(event).isFailure) canOpenClient = true
    }

    private fun loadClients(
        offset: Int = 0,
        pageSize: Int = limit,
        refresh: Boolean = false,
    ) {
        val isNextPage = offset > 0
        _viewState.update {
            if (isNextPage) {
                it.copy(isLoadingNextPage = true, nextPageFailed = false)
            } else {
                it.copy(isLoading = !refresh || it.clients.isEmpty(), isError = false, isLoadingNextPage = false, nextPageFailed = false)
            }
        }
        request?.cancel()
        val query = _viewState.value.query.trim()
        request =
            viewModelScope.launch {
                val result = fetch(pageSize, offset, query)
                ensureActive()
                result
                    .onSuccess { page ->
                        _viewState.update { state ->
                            state.copy(
                                clients = if (isNextPage) (state.clients + page.rows).distinctBy { it.id } else page.rows,
                                clientCount = page.total,
                                isLoading = false,
                                isLoadingNextPage = false,
                            )
                        }
                    }.onFailure { error: Throwable ->
                        if (isNextPage) {
                            _viewState.update { it.copy(isLoadingNextPage = false, nextPageFailed = true) }
                            _viewEvent.send(errorHandler.handleError(error))
                        } else if (refresh && viewState.value.clients.isNotEmpty()) {
                            _viewEvent.send(errorHandler.handleError(error))
                        } else {
                            _viewState.update { it.copy(isLoading = false, isError = true) }
                        }
                    }
            }
    }
}
