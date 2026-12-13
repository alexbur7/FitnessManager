package ru.alexbur.fintess_manager.feature.progress.di

import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.module
import ru.alexbur.fintess_manager.common_presentation.local.CurrentWeight
import org.koin.core.module.dsl.viewModel
import ru.alexbur.fintess_manager.feature.progress.data.LocalProgressRepository
import ru.alexbur.fintess_manager.feature.progress.data.SettingsProgressStore
import ru.alexbur.fintess_manager.feature.progress.domain.ProgressInteractor
import ru.alexbur.fintess_manager.feature.progress.domain.ProgressRepository
import ru.alexbur.fintess_manager.feature.progress.presentation.ProgressViewModel

private fun today() = Clock.System.todayIn(TimeZone.currentSystemDefault())

val progressModule = module {
    single<ProgressRepository> { LocalProgressRepository(get(), SettingsProgressStore(), ::today) }
    single<CurrentWeight> {
        val repository = get<ProgressRepository>()
        CurrentWeight { repository.load().current?.div(10.0) }
    }
    factoryOf(::ProgressInteractor)
    viewModel { ProgressViewModel(get(), get(), ::today) }
}
