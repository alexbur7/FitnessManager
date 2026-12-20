package ru.alexbur.fintess_manager.feature.clients.domain.repository

import ru.alexbur.fintess_manager.feature.clients.domain.models.Invitation
import ru.alexbur.fintess_manager.feature.clients.domain.models.TrainerPreview

internal interface InvitationsRepository {
    suspend fun current(): Invitation?

    suspend fun create(key: String): Invitation

    suspend fun preview(code: String): TrainerPreview

    suspend fun connect(
        code: String,
        key: String,
    ): String
}
