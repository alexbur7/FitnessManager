package ru.alexbur.fintess_manager.feature.clients.data.repository

import kotlinx.coroutines.withContext
import ru.alexbur.fintess_manager.core.DispatcherProvider
import ru.alexbur.fintess_manager.feature.clients.data.api.InvitationsApi
import ru.alexbur.fintess_manager.feature.clients.data.mapper.InvitationMapper
import ru.alexbur.fintess_manager.feature.clients.domain.repository.InvitationsRepository

internal class InvitationsRepositoryImpl(
    private val api: InvitationsApi,
    private val mapper: InvitationMapper,
    private val dispatcherProvider: DispatcherProvider,
) : InvitationsRepository {
    override suspend fun current() =
        withContext(dispatcherProvider.io()) {
            mapper.map(api.current())
        }

    override suspend fun create(key: String) =
        withContext(dispatcherProvider.io()) {
            requireNotNull(mapper.map(api.create(key))) { "Сервер не вернул код приглашения" }
        }

    override suspend fun preview(code: String) =
        withContext(dispatcherProvider.io()) {
            mapper.map(api.preview(code))
        }

    override suspend fun connect(
        code: String,
        key: String,
    ) = withContext(dispatcherProvider.io()) {
        api.connect(code, key).relationshipId.also { require(it.isNotBlank()) { "Не получена связь с тренером" } }
    }
}
