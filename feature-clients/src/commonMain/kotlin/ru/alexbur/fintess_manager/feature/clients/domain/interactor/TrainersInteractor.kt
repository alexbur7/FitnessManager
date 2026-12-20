package ru.alexbur.fintess_manager.feature.clients.domain.interactor

import ru.alexbur.fintess_manager.core.utils.safeRunCatching
import ru.alexbur.fintess_manager.feature.clients.domain.repository.TrainersRepository

internal class TrainersInteractor(
    private val repository: TrainersRepository,
) {
    suspend fun getTrainers(
        limit: Int,
        offset: Int,
        query: String,
    ) = safeRunCatching {
        repository.getTrainers(limit, offset, query)
    }
}
