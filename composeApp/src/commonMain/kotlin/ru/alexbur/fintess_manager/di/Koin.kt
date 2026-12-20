package ru.alexbur.fintess_manager.di

import io.ktor.http.URLProtocol
import io.ktor.http.Url
import org.koin.core.context.startKoin
import ru.alexbur.fintess_manager.feature.progress.di.progressModule
import org.koin.dsl.KoinAppDeclaration
import ru.alexbur.fintess_manager.common_presentation.di.presentationModule
import ru.alexbur.fintess_manager.core.di.baseModule
import ru.alexbur.fintess_manager.feature.calendar.di.calendarModule
import ru.alexbur.fintess_manager.feature.clients.di.clientsModule
import ru.alexbur.fintess_manager.feature.login.di.loginModule
import ru.alexbur.fintess_manager.network.di.apiModule

fun initKoin(
    apiMode: FitnessApiMode = FitnessApiMode.Mock,
    serverEndpoint: String? = null,
    appDeclaration: KoinAppDeclaration = {},
) = startKoin {
    val endpoint = if (apiMode == FitnessApiMode.Server) requireHttpsEndpoint(serverEndpoint) else null
    modules(apiModule, baseModule, presentationModule(endpoint ?: "mock"), fitnessTransport(apiMode, endpoint))
    modules(
        loginModule,
        calendarModule,
        clientsModule,
        progressModule,
        appModule,
    )
    appDeclaration()
}

internal fun initKoinForEndpoint(endpoint: String?) {
    val url = endpoint?.trim()?.takeIf(String::isNotEmpty)
    if (url == null) initKoin() else initKoin(FitnessApiMode.Server, url)
}

internal fun requireHttpsEndpoint(endpoint: String?): String {
    val raw = requireNotNull(endpoint).trim()
    val url = Url(raw)
    require(raw.startsWith("https://", ignoreCase = true) &&
        url.protocol == URLProtocol.HTTPS && url.host.isNotBlank() &&
        url.user == null && url.password == null && '?' !in raw && '#' !in raw) {
        "Укажите базовый HTTPS-адрес сервера без параметров и учётных данных"
    }
    return url.toString().trimEnd('/') + "/"
}
