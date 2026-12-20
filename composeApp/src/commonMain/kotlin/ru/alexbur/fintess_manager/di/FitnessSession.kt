package ru.alexbur.fintess_manager.di

import io.ktor.client.call.body
import io.ktor.client.plugins.api.Send
import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.post
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.encodedPath
import io.ktor.http.isSuccess
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import ru.alexbur.fintess_manager.common_presentation.mediators.PreferenceMediator

internal class SessionExpiry {
    private val events = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val invalidations = events.asSharedFlow()

    fun invalidate() {
        events.tryEmit(Unit)
    }
}

internal class FitnessSessionConfig {
    lateinit var preferences: PreferenceMediator
    lateinit var expiry: SessionExpiry
}

@Serializable
private data class RefreshedTokens(
    @SerialName("access_token") val accessToken: String,
    @SerialName("refresh_token") val refreshToken: String? = null,
)

internal val FitnessSession =
    createClientPlugin("FitnessSession", ::FitnessSessionConfig) {
        val preferences = pluginConfig.preferences
        val expiry = pluginConfig.expiry
        val userAgent = "FitnessManager/1 (${preferences.installationId})"
        val refreshLock = Mutex()
        val replacedAccessTokens = mutableSetOf<String>()
        var latestRefreshAccess: String? = null

        fun invalidate() {
            preferences.saveTokens("", "")
            replacedAccessTokens.clear()
            latestRefreshAccess = null
            expiry.invalidate()
        }

        onRequest { request, _ -> request.headers.set(HttpHeaders.UserAgent, userAgent) }

        on(Send) { request ->
            if (request.url.encodedPath
                    .trim('/')
                    .substringBeforeLast('/')
                    .substringAfterLast('/') == "login"
            ) {
                return@on proceed(request)
            }
            val access = preferences.accessToken
            if (access.isNotBlank()) request.bearerAuth(access)
            val response = proceed(request)
            if (response.response.status != HttpStatusCode.Unauthorized) return@on response

            val renewed =
                refreshLock.withLock {
                    val current = preferences.accessToken
                    if (current != access) {
                        return@withLock current.takeIf { it == latestRefreshAccess && access in replacedAccessTokens }
                    }
                    if (current.isBlank() || preferences.refreshToken.isBlank()) {
                        invalidate()
                        return@withLock null
                    }

                    val renewal = client.post("login/refresh") { bearerAuth(preferences.refreshToken) }
                    when (renewal.status) {
                        HttpStatusCode.BadRequest, HttpStatusCode.Unauthorized -> {
                            invalidate()
                            null
                        }

                        else -> {
                            check(renewal.status.isSuccess()) { "Не удалось обновить сессию" }
                            val tokens = renewal.body<RefreshedTokens>()
                            check(tokens.accessToken.isNotBlank())
                            if (current != latestRefreshAccess) replacedAccessTokens.clear()
                            if (replacedAccessTokens.size >= 16) replacedAccessTokens.clear()
                            replacedAccessTokens.add(current)
                            latestRefreshAccess = tokens.accessToken
                            val refreshToken = tokens.refreshToken?.takeIf(String::isNotBlank) ?: preferences.refreshToken
                            preferences.saveTokens(tokens.accessToken, refreshToken)
                            tokens.accessToken
                        }
                    }
                } ?: return@on response

            request.headers.remove(HttpHeaders.Authorization)
            request.bearerAuth(renewed)
            val retried = proceed(request)
            if (retried.response.status == HttpStatusCode.Unauthorized) {
                refreshLock.withLock {
                    if (preferences.accessToken == renewed) invalidate()
                }
            }
            retried
        }
    }
