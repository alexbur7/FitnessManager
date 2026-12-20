package ru.alexbur.fintess_manager.di

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import kotlinx.serialization.json.Json
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.core.qualifier.named
import org.koin.dsl.module
import ru.alexbur.fintess_manager.common_presentation.mediators.PreferenceMediator
import ru.alexbur.fintess_manager.common_presentation.session.RoleProvider
import ru.alexbur.fintess_manager.data.account.AccountApi
import ru.alexbur.fintess_manager.data.account.AccountMapper
import ru.alexbur.fintess_manager.data.account.AccountRepositoryImpl
import ru.alexbur.fintess_manager.domain.account.AccountInteractor
import ru.alexbur.fintess_manager.domain.account.AccountRepository
import ru.alexbur.fintess_manager.mock_api.mockApiClient
import ru.alexbur.fintess_manager.network.di.configureApi
import ru.alexbur.fintess_manager.presentation.account.ProfileViewModel
import ru.alexbur.fintess_manager.presentation.account.RoleViewModel
import ru.alexbur.fintess_manager.presentation.app.AppViewModel
import ru.alexbur.fintess_manager.presentation.main.MainViewModel

enum class FitnessApiMode { Mock, Server }

internal fun fitnessTransport(
    mode: FitnessApiMode,
    endpoint: String?,
    persistentMock: Boolean = true,
) = module {
    single { SessionExpiry() }
    single<HttpClient>(named("fitness")) {
        val json: Json = get()
        val sessionPreferences: PreferenceMediator = get()
        val sessionExpiry: SessionExpiry = get()
        val configureSession: HttpClientConfig<*>.() -> Unit = {
            install(FitnessSession) {
                preferences = sessionPreferences
                expiry = sessionExpiry
            }
        }
        when (mode) {
            FitnessApiMode.Mock -> {
                mockApiClient(json, persistent = persistentMock, configure = configureSession)
            }

            FitnessApiMode.Server -> {
                HttpClient {
                    configureApi(json, requireNotNull(endpoint))
                    configureSession()
                }
            }
        }
    }
}

val appModule =
    module {
        single { AccountApi(get(named("fitness"))) }
        factoryOf(::AccountMapper)
        single<AccountRepository> { AccountRepositoryImpl(get(), get(), get()) }
        singleOf(::AccountInteractor)
        single<RoleProvider> { get<AccountInteractor>() }
        viewModelOf(::AppViewModel)
        viewModelOf(::MainViewModel)
        viewModelOf(::RoleViewModel)
        viewModelOf(::ProfileViewModel)
    }
