package ru.alexbur.fintess_manager.feature.clients.presentation.trainers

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
import ru.alexbur.fintess_manager.common_presentation.error_handler.FitnessManagerErrorHandler
import ru.alexbur.fintess_manager.common_presentation.mvi.ShowSnackBar
import ru.alexbur.fintess_manager.feature.clients.domain.interactor.TrainersInteractor
import ru.alexbur.fintess_manager.feature.clients.domain.models.Trainer
import ru.alexbur.fintess_manager.feature.clients.domain.models.TrainersPage
import ru.alexbur.fintess_manager.feature.clients.domain.repository.TrainersRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class TrainersViewModelTest {
    @Test
    fun `late failure cannot replace current results and connection clears search`() =
        runTest {
            Dispatchers.setMain(StandardTestDispatcher(testScheduler))
            try {
                val slow = CompletableDeferred<TrainersPage>()
                val queries = mutableListOf<String>()
                val repository =
                    object : TrainersRepository {
                        override suspend fun getTrainers(
                            limit: Int,
                            offset: Int,
                            query: String,
                        ): TrainersPage {
                            queries.add(query)
                            if (query == "Старый") return withContext(NonCancellable) { slow.await() }
                            return TrainersPage(listOf(Trainer("rel", query, 23)), 1)
                        }

                        override suspend fun getDetail(relationshipId: String) = error("unused")

                        override suspend fun getTrainings(
                            relationshipId: String,
                            date: String,
                        ) = error("unused")
                    }
                val model =
                    TrainersViewModel(
                        TrainersInteractor(repository),
                        object : FitnessManagerErrorHandler {
                            override fun handleError(error: Throwable) = ShowSnackBar("Ошибка")
                        },
                    )
                runCurrent()
                model.search("Старый")
                runCurrent()
                assertTrue(model.viewState.value.isLoading)
                model.search("Новый")
                runCurrent()
                val latest = model.viewState.value
                assertEquals("Новый", latest.clients.single().name)
                assertEquals("23 тренировки", latest.clients.single().subtitle)
                slow.completeExceptionally(IllegalStateException("late"))
                runCurrent()
                assertEquals(latest, model.viewState.value)
                model.resetFilterAndReload()
                runCurrent()
                assertEquals(listOf("", "Старый", "Новый", ""), queries)
            } finally {
                Dispatchers.resetMain()
            }
        }
}
