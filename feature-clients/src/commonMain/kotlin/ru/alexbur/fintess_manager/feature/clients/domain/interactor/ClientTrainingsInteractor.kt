package ru.alexbur.fintess_manager.feature.clients.domain.interactor

import ru.alexbur.fintess_manager.core.utils.safeRunCatching
import ru.alexbur.fintess_manager.feature.clients.domain.repository.ClientTrainingsRepository

internal class ClientTrainingsInteractor(
    private val repository: ClientTrainingsRepository,
) {
    fun observeChanges(relationshipId: String) = repository.observeChanges(relationshipId)

    suspend fun getClientDetail(relationshipId: String) = safeRunCatching {
        repository.getClientDetail(relationshipId)
    }

    suspend fun getClientTrainings(relationshipId: String, date: String) = safeRunCatching {
        repository.getClientTrainings(relationshipId, date)
    }
}
