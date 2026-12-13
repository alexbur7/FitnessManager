package ru.alexbur.fintess_manager.network.di

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.http.ContentType
import kotlinx.serialization.json.Json
import org.koin.dsl.module
import ru.alexbur.fintess_manager.network.data.converter.ApiConverter
import ru.alexbur.fintess_manager.network.di.qualifiers.baseUrl

val apiModule = module {
    single(baseUrl()) {
        ApiClient.provideBaseUrl()
    }
    single {
        ApiClient.provideJson()
    }
    single {
        val json = get<Json>()
        val url = get<String>(baseUrl())
        HttpClient { configureApi(json, url) }
    }
}

private object ApiClient {

    fun provideBaseUrl(): String {
        return "http://192.168.1.40:8080/"
    }

    fun provideJson(): Json {
        return Json {
            ignoreUnknownKeys = true
        }
    }
}

// The transport is the only difference between the real client and the mock.
fun HttpClientConfig<*>.configureApi(json: Json, baseUrl: String) {
    install(ContentNegotiation) {
        register(ContentType.Application.Json, ApiConverter(json))
    }
    defaultRequest { url(baseUrl) }
    install(HttpTimeout) { requestTimeoutMillis = 30_000 }
}
