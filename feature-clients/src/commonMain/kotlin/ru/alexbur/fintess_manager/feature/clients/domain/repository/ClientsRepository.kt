package ru.alexbur.fintess_manager.feature.clients.domain.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import ru.alexbur.fintess_manager.feature.clients.domain.models.ClientsPage

internal interface ClientsRepository {
    val changes: Flow<Unit> get() = emptyFlow()
    suspend fun getClients(limit: Int, offset: Int, query: String = ""): ClientsPage
}
