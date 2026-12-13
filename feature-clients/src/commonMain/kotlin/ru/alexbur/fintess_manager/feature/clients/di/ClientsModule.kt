package ru.alexbur.fintess_manager.feature.clients.di

import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import ru.alexbur.fintess_manager.feature.clients.data.repository.LocalClientsRepository
import ru.alexbur.fintess_manager.feature.clients.data.repository.LocalTrainingsRepository
import ru.alexbur.fintess_manager.feature.clients.domain.interactor.ClientTrainingsInteractor
import ru.alexbur.fintess_manager.feature.clients.domain.interactor.ClientsInteractor
import ru.alexbur.fintess_manager.feature.clients.domain.interactor.RelationshipsInteractor
import ru.alexbur.fintess_manager.feature.clients.domain.repository.ClientsRepository
import ru.alexbur.fintess_manager.feature.clients.presentation.detail.ClientTrainingsViewModel
import ru.alexbur.fintess_manager.feature.clients.presentation.invitation.InvitationViewModel
import ru.alexbur.fintess_manager.feature.clients.presentation.list.ClientsViewModel
import ru.alexbur.fintess_manager.feature.clients.presentation.trainers.TrainersViewModel

val clientsModule = module {
    factoryOf(::LocalClientsRepository) { bind<ClientsRepository>() }
    factoryOf(::ClientsInteractor)
    factoryOf(::RelationshipsInteractor)
    viewModelOf(::ClientsViewModel)
    viewModelOf(::InvitationViewModel)
    viewModelOf(::TrainersViewModel)
    viewModel { parameters ->
        val relationshipId = parameters.get<String>()
        val trainerProfile = parameters.get<Boolean>()
        val repository = LocalTrainingsRepository(get(), trainerProfile, get())
        ClientTrainingsViewModel(relationshipId, ClientTrainingsInteractor(repository), get(), trainerProfile)
    }
}
