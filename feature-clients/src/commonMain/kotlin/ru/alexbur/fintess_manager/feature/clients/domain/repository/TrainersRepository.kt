package ru.alexbur.fintess_manager.feature.clients.domain.repository

import ru.alexbur.fintess_manager.feature.clients.domain.models.TrainersPage

internal interface TrainersRepository : ClientTrainingsRepository {
    suspend fun getTrainers(
        limit: Int,
        offset: Int,
        query: String,
    ): TrainersPage
}
