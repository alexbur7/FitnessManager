package ru.alexbur.fintess_manager.feature.progress.di

import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.core.qualifier.named
import org.koin.dsl.module
import ru.alexbur.fintess_manager.common_presentation.session.RoleProvider
import ru.alexbur.fintess_manager.feature.progress.data.ProgressApi
import ru.alexbur.fintess_manager.feature.progress.data.ProgressMapper
import ru.alexbur.fintess_manager.feature.progress.data.ProgressRepositoryImpl
import ru.alexbur.fintess_manager.feature.progress.domain.ProgressInteractor
import ru.alexbur.fintess_manager.feature.progress.domain.ProgressRepository
import ru.alexbur.fintess_manager.feature.progress.presentation.ProgressViewModel

val progressModule =
    module {
        single { ProgressApi(get(named("fitness"))) }
        factoryOf(::ProgressMapper)
        factoryOf(::ProgressRepositoryImpl) { bind<ProgressRepository>() }
        factoryOf(::ProgressInteractor)
        viewModel {
            val session = get<RoleProvider>()
            ProgressViewModel(get(), get()) { Clock.System.todayIn(TimeZone.of(session.timeZone)) }
        }
    }
