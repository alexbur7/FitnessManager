package ru.alexbur.fintess_manager.feature.clients.domain.interactor

import ru.alexbur.fintess_manager.core.utils.safeRunCatching
import ru.alexbur.fintess_manager.feature.clients.domain.repository.ClientTrainingsRepository

internal class ClientTrainingsInteractor(
    private val repository: ClientTrainingsRepository,
) {
    suspend fun getDetail(relationshipId: String) =
        safeRunCatching {
            repository.getDetail(relationshipId)
        }

    suspend fun getTrainings(
        relationshipId: String,
        date: String,
    ) = safeRunCatching {
        repository.getTrainings(relationshipId, date)
    }
}
