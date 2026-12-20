package ru.alexbur.fintess_manager.feature.clients.data.mapper

import kotlinx.datetime.LocalDate
import ru.alexbur.fintess_manager.feature.clients.data.models.response.TrainerDetailResponse
import ru.alexbur.fintess_manager.feature.clients.data.models.response.TrainerResponse
import ru.alexbur.fintess_manager.feature.clients.domain.models.Trainer
import ru.alexbur.fintess_manager.feature.clients.domain.models.TrainerDetail

internal class TrainerMapper {
    fun map(dto: TrainerResponse) =
        Trainer(
            relationshipId = dto.relationshipId,
            name = "${dto.firstName} ${dto.lastName}",
            totalWorkouts = dto.totalWorkouts,
        )

    fun map(dto: TrainerDetailResponse) =
        TrainerDetail(
            name = "${dto.firstName} ${dto.lastName}",
            remainingWorkouts = dto.remainingWorkouts,
            workoutsStatus = dto.workoutsStatus,
            clientSince = LocalDate.parse(dto.since),
            totalWorkouts = dto.totalWorkouts,
        )
}
