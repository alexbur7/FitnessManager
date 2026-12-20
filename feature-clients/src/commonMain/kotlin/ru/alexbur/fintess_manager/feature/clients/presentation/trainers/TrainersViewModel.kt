package ru.alexbur.fintess_manager.feature.clients.presentation.trainers

import ru.alexbur.fintess_manager.common_presentation.error_handler.FitnessManagerErrorHandler
import ru.alexbur.fintess_manager.common_presentation.utils.computeAvatarGradient
import ru.alexbur.fintess_manager.feature.clients.domain.interactor.TrainersInteractor
import ru.alexbur.fintess_manager.feature.clients.presentation.detail.computeInitials
import ru.alexbur.fintess_manager.feature.clients.presentation.detail.workoutCount
import ru.alexbur.fintess_manager.feature.clients.presentation.list.ClientItem
import ru.alexbur.fintess_manager.feature.clients.presentation.list.DirectoryPage
import ru.alexbur.fintess_manager.feature.clients.presentation.list.DirectoryViewModel

internal class TrainersViewModel(
    interactor: TrainersInteractor,
    errorHandler: FitnessManagerErrorHandler,
) : DirectoryViewModel(
        errorHandler = errorHandler,
        detailRoute = ::TrainerDetailRoute,
        fetch = { limit, offset, query ->
            interactor.getTrainers(limit, offset, query).map { page ->
                val rows =
                    page.trainers.map {
                        ClientItem(
                            id = it.relationshipId,
                            initials = computeInitials(it.name),
                            name = it.name,
                            subtitle = workoutCount(it.totalWorkouts),
                            avatarGradient = computeAvatarGradient(it.relationshipId),
                        )
                    }
                DirectoryPage(rows, page.total)
            }
        },
    )
