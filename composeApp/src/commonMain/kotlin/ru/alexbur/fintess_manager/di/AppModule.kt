package ru.alexbur.fintess_manager.di

import com.russhwolf.settings.Settings
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import ru.alexbur.fintess_manager.common_presentation.local.FitnessStore
import ru.alexbur.fintess_manager.data.local.LocalFitnessStore
import ru.alexbur.fintess_manager.presentation.account.ProfileViewModel
import ru.alexbur.fintess_manager.presentation.account.RoleViewModel
import ru.alexbur.fintess_manager.presentation.app.AppViewModel

val appModule = module {
    single<Settings> { Settings() }
    single<FitnessStore> { get<LocalFitnessStore>() }
    single {
        val settings = get<Settings>()
        val key = "demo.fitness.v1"
        LocalFitnessStore(settings.getStringOrNull(key), { settings.putString(key, it) })
    }
    viewModelOf(::AppViewModel)
    viewModelOf(::RoleViewModel)
    viewModelOf(::ProfileViewModel)
}
