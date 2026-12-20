package ru.alexbur.fintess_manager.feature.clients.di

import kotlinx.datetime.TimeZone
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.core.qualifier.named
import org.koin.dsl.module
import ru.alexbur.fintess_manager.common_presentation.session.RoleProvider
import ru.alexbur.fintess_manager.feature.clients.data.api.ClientTrainingsApi
import ru.alexbur.fintess_manager.feature.clients.data.api.ClientsApi
import ru.alexbur.fintess_manager.feature.clients.data.api.InvitationsApi
import ru.alexbur.fintess_manager.feature.clients.data.api.TrainersApi
import ru.alexbur.fintess_manager.feature.clients.data.mapper.ClientDetailMapper
import ru.alexbur.fintess_manager.feature.clients.data.mapper.ClientTrainingMapper
import ru.alexbur.fintess_manager.feature.clients.data.mapper.ClientsMapper
import ru.alexbur.fintess_manager.feature.clients.data.mapper.InvitationMapper
import ru.alexbur.fintess_manager.feature.clients.data.mapper.TrainerMapper
import ru.alexbur.fintess_manager.feature.clients.data.repository.ClientTrainingsRepositoryImpl
import ru.alexbur.fintess_manager.feature.clients.data.repository.ClientsRepositoryImpl
import ru.alexbur.fintess_manager.feature.clients.data.repository.InvitationsRepositoryImpl
import ru.alexbur.fintess_manager.feature.clients.data.repository.TrainersRepositoryImpl
import ru.alexbur.fintess_manager.feature.clients.domain.interactor.ClientTrainingsInteractor
import ru.alexbur.fintess_manager.feature.clients.domain.interactor.ClientsInteractor
import ru.alexbur.fintess_manager.feature.clients.domain.interactor.RelationshipsInteractor
import ru.alexbur.fintess_manager.feature.clients.domain.interactor.TrainersInteractor
import ru.alexbur.fintess_manager.feature.clients.domain.repository.ClientTrainingsRepository
import ru.alexbur.fintess_manager.feature.clients.domain.repository.ClientsRepository
import ru.alexbur.fintess_manager.feature.clients.domain.repository.InvitationsRepository
import ru.alexbur.fintess_manager.feature.clients.domain.repository.TrainersRepository
import ru.alexbur.fintess_manager.feature.clients.presentation.detail.ClientTrainingsViewModel
import ru.alexbur.fintess_manager.feature.clients.presentation.invitation.InvitationViewModel
import ru.alexbur.fintess_manager.feature.clients.presentation.list.ClientsViewModel
import ru.alexbur.fintess_manager.feature.clients.presentation.trainers.TrainersViewModel

val clientsModule =
    module {
        single { ClientsApi(get(named("fitness"))) }
        single { TrainersApi(get(named("fitness"))) }
        single { ClientTrainingsApi(get(named("fitness"))) }
        single { InvitationsApi(get(named("fitness"))) }

        factoryOf(::ClientsMapper)
        factoryOf(::ClientDetailMapper)
        factoryOf(::ClientTrainingMapper)
        factoryOf(::TrainerMapper)
        factoryOf(::InvitationMapper)
        factoryOf(::ClientsRepositoryImpl) { bind<ClientsRepository>() }
        factoryOf(::ClientTrainingsRepositoryImpl) { bind<ClientTrainingsRepository>() }
        factoryOf(::TrainersRepositoryImpl) { bind<TrainersRepository>() }
        factoryOf(::InvitationsRepositoryImpl) { bind<InvitationsRepository>() }
        factoryOf(::ClientsInteractor)
        factoryOf(::TrainersInteractor)
        factoryOf(::RelationshipsInteractor)
        viewModelOf(::ClientsViewModel)
        viewModel { InvitationViewModel(get(), get(), TimeZone.of(get<RoleProvider>().timeZone)) }
        viewModelOf(::TrainersViewModel)
        viewModel { parameters ->
            val relationshipId = parameters.get<String>()
            val trainerProfile = parameters.get<Boolean>()
            val repository = if (trainerProfile) get<TrainersRepository>() else get<ClientTrainingsRepository>()
            ClientTrainingsViewModel(
                relationshipId,
                ClientTrainingsInteractor(repository),
                get(),
                trainerProfile,
                TimeZone.of(get<RoleProvider>().timeZone),
            )
        }
    }
