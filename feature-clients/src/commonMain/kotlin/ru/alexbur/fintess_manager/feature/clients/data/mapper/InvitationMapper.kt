package ru.alexbur.fintess_manager.feature.clients.data.mapper

import kotlinx.datetime.LocalDate
import ru.alexbur.fintess_manager.feature.clients.data.models.response.InvitationResponse
import ru.alexbur.fintess_manager.feature.clients.data.models.response.TrainerPreviewResponse
import ru.alexbur.fintess_manager.feature.clients.domain.models.Invitation
import ru.alexbur.fintess_manager.feature.clients.domain.models.TrainerPreview

internal class InvitationMapper {
    fun map(dto: InvitationResponse) =
        dto.invitation?.let {
            Invitation(it.code, LocalDate.parse(it.expiresOn))
        }

    fun map(dto: TrainerPreviewResponse) =
        TrainerPreview(
            name = "${dto.firstName} ${dto.lastName}",
            specialty = dto.specialty,
            experienceYears = dto.experienceYears,
        )
}
