package ru.alexbur.fintess_manager.feature.clients.domain.interactor

import ru.alexbur.fintess_manager.core.utils.safeRunCatching
import ru.alexbur.fintess_manager.feature.clients.domain.repository.InvitationsRepository

internal class RelationshipsInteractor(
    private val repository: InvitationsRepository,
) {
    suspend fun current() = safeRunCatching { repository.current() }

    suspend fun renew(key: String) = safeRunCatching { repository.create(key) }

    suspend fun find(code: String) = safeRunCatching { repository.preview(code) }

    suspend fun connect(
        code: String,
        key: String,
    ) = safeRunCatching { repository.connect(code, key) }
}
