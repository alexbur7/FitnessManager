package ru.alexbur.fintess_manager.feature.clients.domain.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import ru.alexbur.fintess_manager.feature.clients.domain.models.RelationshipDetail
import ru.alexbur.fintess_manager.feature.clients.domain.models.ClientTraining

internal interface ClientTrainingsRepository {
    fun observeChanges(relationshipId: String): Flow<Unit> = emptyFlow()
    suspend fun getClientDetail(relationshipId: String): RelationshipDetail
    suspend fun getClientTrainings(relationshipId: String, date: String): List<ClientTraining>
}
