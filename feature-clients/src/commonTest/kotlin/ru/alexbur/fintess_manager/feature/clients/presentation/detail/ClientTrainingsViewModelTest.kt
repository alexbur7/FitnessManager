package ru.alexbur.fintess_manager.feature.clients.presentation.detail

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import ru.alexbur.fintess_manager.common_presentation.error_handler.FitnessManagerErrorHandler
import ru.alexbur.fintess_manager.common_presentation.mvi.ShowSnackBar
import ru.alexbur.fintess_manager.feature.clients.domain.interactor.ClientTrainingsInteractor
import ru.alexbur.fintess_manager.feature.clients.domain.models.ClientDetail
import ru.alexbur.fintess_manager.feature.clients.domain.models.ClientTraining
import ru.alexbur.fintess_manager.feature.clients.domain.models.ClientTrainingStatus
import ru.alexbur.fintess_manager.feature.clients.domain.repository.ClientTrainingsRepository
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ClientTrainingsViewModelTest {
    private val repository = FakeRepository()
    private val errors = mutableListOf<Throwable>()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `late initial trainings and profile cannot replace selected day`() =
        runTest {
            val vm = createViewModel()
            runCurrent()
            val day =
                vm.viewState.value.days
                    .first { !it.isToday }
            vm.obtainAction(ClientTrainingsAction.DaySelected(day.number))
            runCurrent()
            assertEquals(day.date.toString(), repository.requests.last().date)
            repository.requests
                .last()
                .response
                .complete(listOf(training(2)))
            runCurrent()

            val selected = vm.viewState.value
            assertTrue(selected.isDetailLoading)
            assertFalse(selected.isTrainingsLoading)
            assertEquals(day.number, selected.selectedDayNumber)
            assertEquals("${day.name} — 1 тренировка", selected.sectionTitle)
            assertEquals(2L, selected.trainings.single().id)

            repository.requests
                .first()
                .response
                .complete(listOf(training(1)))
            runCurrent()
            assertEquals(selected, vm.viewState.value)
            repository.profileReady.complete(Unit)
            runCurrent()
            val loaded = vm.viewState.value
            assertEquals("Иван", loaded.clientName)
            assertFalse(loaded.isDetailLoading)
            assertEquals(selected.selectedDayNumber, loaded.selectedDayNumber)
            assertEquals(selected.trainings, loaded.trainings)
            assertEquals(selected.sectionTitle, loaded.sectionTitle)
        }

    @Test
    fun `cancelled request cannot surface an error while the new day is loading`() =
        runTest {
            repository.profileReady.complete(Unit)
            val vm = createViewModel()
            runCurrent()
            val day =
                vm.viewState.value.days
                    .first { !it.isToday }
            vm.obtainAction(ClientTrainingsAction.DaySelected(day.number))
            runCurrent()
            repository.requests
                .first()
                .response
                .completeExceptionally(IllegalStateException("old day"))
            runCurrent()
            assertTrue(vm.viewState.value.isTrainingsLoading)
            assertFalse(vm.viewState.value.isTrainingsError)
            assertTrue(errors.isEmpty())
            repository.requests
                .last()
                .response
                .complete(emptyList())
            runCurrent()
            assertEquals("${day.name} — 0 тренировок", vm.viewState.value.sectionTitle)
        }

    @Test
    fun `new day clears previous title and retry reloads only the failed date`() =
        runTest {
            repository.profileReady.complete(Unit)
            val vm = createViewModel()
            runCurrent()
            repository.requests
                .single()
                .response
                .complete(listOf(training(1)))
            runCurrent()
            assertEquals("Сегодня — 1 тренировка", vm.viewState.value.sectionTitle)

            val day =
                vm.viewState.value.days
                    .first { !it.isToday }
            vm.obtainAction(ClientTrainingsAction.DaySelected(day.number))
            assertTrue(
                vm.viewState.value.trainings
                    .isEmpty(),
            )
            assertTrue(
                vm.viewState.value.sectionTitle
                    .isEmpty(),
            )
            runCurrent()
            repository.requests
                .last()
                .response
                .completeExceptionally(IllegalStateException("failed"))
            runCurrent()
            assertTrue(vm.viewState.value.isTrainingsError)
            assertTrue(
                vm.viewState.value.sectionTitle
                    .isEmpty(),
            )
            assertEquals(1, errors.size)

            vm.obtainAction(ClientTrainingsAction.RetryTrainings)
            runCurrent()
            assertTrue(vm.viewState.value.isTrainingsLoading)
            assertFalse(vm.viewState.value.isTrainingsError)
            assertEquals(day.date.toString(), repository.requests.last().date)
            repository.requests
                .last()
                .response
                .complete(listOf(training(2)))
            runCurrent()
            assertEquals("${day.name} — 1 тренировка", vm.viewState.value.sectionTitle)
            assertEquals(1, repository.profileCalls)
        }

    private fun createViewModel() =
        ClientTrainingsViewModel(
            relationshipId = "client",
            interactor = ClientTrainingsInteractor(repository),
            errorHandler =
                object : FitnessManagerErrorHandler {
                    override fun handleError(error: Throwable): ShowSnackBar {
                        errors.add(error)
                        return ShowSnackBar("Ошибка")
                    }
                },
        )

    private fun training(id: Long) = ClientTraining(id, "10:00", "11:00", 60, "Тренировка", ClientTrainingStatus.ACTIVE)

    private class Request(
        val date: String,
    ) {
        val response = CompletableDeferred<List<ClientTraining>>()
    }

    private class FakeRepository : ClientTrainingsRepository {
        val requests = mutableListOf<Request>()
        val profileReady = CompletableDeferred<Unit>()
        var profileCalls = 0

        override suspend fun getDetail(relationshipId: String): ClientDetail {
            profileCalls++
            profileReady.await()
            return ClientDetail(relationshipId, "Иван", 5, null, 70.0, 180, 30, LocalDate(2025, 1, 1))
        }

        override suspend fun getTrainings(
            relationshipId: String,
            date: String,
        ): List<ClientTraining> {
            val request = Request(date)
            requests.add(request)
            // Имитируем ответ, который всё равно пришёл после отмены запроса.
            return withContext(NonCancellable) { request.response.await() }
        }
    }
}
