package ru.alexbur.fintess_manager.feature.clients.data.repository

import kotlinx.coroutines.withContext
import ru.alexbur.fintess_manager.core.DispatcherProvider
import ru.alexbur.fintess_manager.feature.clients.data.api.TrainersApi
import ru.alexbur.fintess_manager.feature.clients.data.mapper.ClientTrainingMapper
import ru.alexbur.fintess_manager.feature.clients.data.mapper.TrainerMapper
import ru.alexbur.fintess_manager.feature.clients.domain.models.TrainersPage
import ru.alexbur.fintess_manager.feature.clients.domain.repository.TrainersRepository

internal class TrainersRepositoryImpl(
    private val api: TrainersApi,
    private val mapper: TrainerMapper,
    private val trainingMapper: ClientTrainingMapper,
    private val dispatcherProvider: DispatcherProvider,
) : TrainersRepository {
    override suspend fun getTrainers(
        limit: Int,
        offset: Int,
        query: String,
    ) = withContext(dispatcherProvider.io()) {
        val page = api.getTrainers(limit, offset, query)
        TrainersPage(page.trainers.map(mapper::map), page.total)
    }

    override suspend fun getDetail(relationshipId: String) =
        withContext(dispatcherProvider.io()) {
            mapper.map(api.getDetail(relationshipId))
        }

    override suspend fun getTrainings(
        relationshipId: String,
        date: String,
    ) = withContext(dispatcherProvider.io()) {
        api.getTrainings(relationshipId, date).trainings.map(trainingMapper::map)
    }
}
