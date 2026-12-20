package ru.alexbur.fintess_manager.feature.clients.domain.repository

import ru.alexbur.fintess_manager.feature.clients.domain.models.ClientTraining
import ru.alexbur.fintess_manager.feature.clients.domain.models.RelationshipDetail

internal interface ClientTrainingsRepository {
    suspend fun getDetail(relationshipId: String): RelationshipDetail

    suspend fun getTrainings(
        relationshipId: String,
        date: String,
    ): List<ClientTraining>
}
