package ru.alexbur.fintess_manager.network.di

import io.ktor.client.HttpClientConfig
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.http.ContentType
import kotlinx.serialization.json.Json
import org.koin.dsl.module
import ru.alexbur.fintess_manager.network.data.converter.ApiConverter

val apiModule =
    module {
        single { Json { ignoreUnknownKeys = true } }
    }

// The transport is the only difference between the real client and the mock.
fun HttpClientConfig<*>.configureApi(
    json: Json,
    baseUrl: String,
) {
    followRedirects = false
    install(ContentNegotiation) {
        register(ContentType.Application.Json, ApiConverter(json))
    }
    defaultRequest { url(baseUrl) }
    install(HttpTimeout) { requestTimeoutMillis = 30_000 }
}
