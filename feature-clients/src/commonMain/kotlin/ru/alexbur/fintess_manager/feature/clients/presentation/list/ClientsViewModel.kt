package ru.alexbur.fintess_manager.feature.clients.presentation.list

import ru.alexbur.fintess_manager.common_presentation.error_handler.FitnessManagerErrorHandler
import ru.alexbur.fintess_manager.common_presentation.utils.computeAvatarGradient
import ru.alexbur.fintess_manager.feature.clients.domain.interactor.ClientsInteractor
import ru.alexbur.fintess_manager.feature.clients.domain.models.Client
import ru.alexbur.fintess_manager.feature.clients.presentation.detail.ClientTrainingsRoute
import ru.alexbur.fintess_manager.feature.clients.presentation.detail.computeInitials
import ru.alexbur.fintess_manager.feature.clients.presentation.detail.workoutCount

internal class ClientsViewModel(
    interactor: ClientsInteractor,
    errorHandler: FitnessManagerErrorHandler,
) : DirectoryViewModel(
        errorHandler = errorHandler,
        detailRoute = ::ClientTrainingsRoute,
        fetch = { limit, offset, query ->
            interactor.getClients(limit, offset, query).map { page ->
                DirectoryPage(page.clients.map { it.toClientItem() }, page.total)
            }
        },
    )

private fun Client.toClientItem(): ClientItem {
    val count = workoutCount(remainingWorkouts)
    return ClientItem(
        id = relationshipsId,
        initials = computeInitials(name),
        name = name,
        subtitle = if (workoutsStatus != null) "$count — $workoutsStatus" else "$count осталось",
        avatarGradient = computeAvatarGradient(relationshipsId),
    )
}
