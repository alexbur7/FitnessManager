package ru.alexbur.fintess_manager.feature.clients.presentation.list

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import ru.alexbur.fintess_manager.common_presentation.error_handler.FitnessManagerErrorHandler
import ru.alexbur.fintess_manager.common_presentation.mvi.Navigation
import ru.alexbur.fintess_manager.common_presentation.mvi.ShowSnackBar
import ru.alexbur.fintess_manager.feature.clients.domain.interactor.ClientsInteractor
import ru.alexbur.fintess_manager.feature.clients.domain.models.Client
import ru.alexbur.fintess_manager.feature.clients.domain.models.ClientsPage
import ru.alexbur.fintess_manager.feature.clients.domain.repository.ClientsRepository
import ru.alexbur.fintess_manager.feature.clients.presentation.detail.ClientTrainingsRoute
import ru.alexbur.fintess_manager.feature.clients.presentation.list.content.nextPageOffset
import ru.alexbur.fintess_manager.navigation.Route
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ClientsViewModelTest {
    @Test
    fun `rapid taps open only the first client until the list resumes`() =
        withClients { model, _ ->
            val routes = collectRoutes(model)
            model.onListResumed()
            runCurrent()
            val clients = model.viewState.value.clients

            model.onClientClicked(clients[0])
            model.onClientClicked(clients[0])
            model.onClientClicked(clients[1])
            runCurrent()
            model.onClientClicked(clients[0])
            runCurrent()

            assertEquals(listOf(ClientTrainingsRoute("1")), routes)
        }

    @Test
    fun `taps before resume or after pause do not navigate`() =
        withClients { model, _ ->
            val routes = collectRoutes(model)
            runCurrent()
            val client =
                model.viewState.value.clients
                    .first()

            model.onClientClicked(client)
            model.onListResumed()
            model.onListPaused()
            model.onClientClicked(client)
            runCurrent()
            assertTrue(routes.isEmpty())
        }

    @Test
    fun `returning to the list allows immediate reopening of the same client`() =
        withClients { model, _ ->
            val routes = collectRoutes(model)
            runCurrent()
            val client =
                model.viewState.value.clients
                    .first()

            model.onListResumed()
            model.onClientClicked(client)
            runCurrent()
            assertEquals(listOf(ClientTrainingsRoute("1")), routes)

            model.onListPaused()
            model.onListResumed()
            model.onClientClicked(client)
            runCurrent()

            assertEquals(listOf(ClientTrainingsRoute("1"), ClientTrainingsRoute("1")), routes)
        }

    private fun TestScope.collectRoutes(model: ClientsViewModel): List<Route> {
        val routes = mutableListOf<Route>()
        backgroundScope.launch {
            model.viewEvent.collect { event ->
                if (event is Navigation) routes.add(event.route)
            }
        }
        return routes
    }

    @Test
    fun `scrolling after an empty initial layout loads all 41 clients once`() =
        withClients { model, repository ->
            fun scrollTo(lastVisibleIndex: Int?) {
                val count = model.viewState.value.clients.size
                nextPageOffset(count, lastVisibleIndex)?.let(model::loadNextPage)
            }

            scrollTo(null)
            runCurrent()
            scrollTo(15)
            runCurrent()
            assertEquals(listOf(0), repository.offsets)

            scrollTo(16)
            scrollTo(19)
            assertTrue(model.viewState.value.isLoadingNextPage)
            runCurrent()
            model.loadNextPage(20) // Late event from the previous layout.
            runCurrent()
            assertEquals(listOf(0, 20), repository.offsets)

            scrollTo(36)
            runCurrent()
            scrollTo(40)
            runCurrent()
            assertEquals(listOf(0, 20, 40), repository.offsets)
            assertEquals(
                (1..41).map { it.toString() },
                model.viewState.value.clients
                    .map { it.id },
            )
        }

    @Test
    fun `a failed page can be retried at the same offset without losing earlier rows`() =
        withClients { model, repository ->
            runCurrent()
            repository.failNextRequest = true
            model.loadNextPage(20)
            runCurrent()
            assertFalse(model.viewState.value.isLoadingNextPage)
            assertEquals(20, model.viewState.value.clients.size)
            assertEquals(listOf(0, 20), repository.offsets)

            model.loadNextPage(20)
            runCurrent()
            assertEquals(listOf(0, 20, 20), repository.offsets)
            assertEquals(40, model.viewState.value.clients.size)
        }

    @Test
    fun `prefetch key changes when consecutive pages fit in the viewport`() {
        assertNull(nextPageOffset(0, null))
        assertNull(nextPageOffset(20, null))
        assertEquals(20, nextPageOffset(20, 19))
        assertEquals(40, nextPageOffset(40, 39))
    }

    @Test
    fun `search restarts at first page and trims the request`() =
        withClients { model, repository ->
            runCurrent()
            model.loadNextPage(20)
            runCurrent()
            model.search("  Алексей ")
            assertTrue(
                model.viewState.value.clients
                    .isEmpty(),
            )
            runCurrent()
            assertEquals(listOf(0, 20, 0), repository.offsets)
            assertEquals("Алексей", repository.queries.last())
            model.search("")
            runCurrent()
            assertEquals("", repository.queries.last())
        }

    private fun withClients(block: TestScope.(ClientsViewModel, FakeRepository) -> Unit) =
        runTest {
            Dispatchers.setMain(StandardTestDispatcher(testScheduler))
            try {
                val repository = FakeRepository()
                val errorHandler =
                    object : FitnessManagerErrorHandler {
                        override fun handleError(error: Throwable) = ShowSnackBar("Ошибка загрузки")
                    }
                block(ClientsViewModel(ClientsInteractor(repository), errorHandler), repository)
            } finally {
                Dispatchers.resetMain()
            }
        }

    private class FakeRepository : ClientsRepository {
        val queries = mutableListOf<String>()
        val offsets = mutableListOf<Int>()
        var failNextRequest = false

        override suspend fun getClients(
            limit: Int,
            offset: Int,
            query: String,
        ): ClientsPage {
            queries.add(query)
            offsets.add(offset)
            if (failNextRequest) {
                failNextRequest = false
                error("Page unavailable")
            }
            val clients =
                (offset + 1..minOf(offset + limit, 41)).map { id ->
                    Client(id.toString(), "Клиент $id", 1, null)
                }
            return ClientsPage(clients, total = 41)
        }
    }
}
