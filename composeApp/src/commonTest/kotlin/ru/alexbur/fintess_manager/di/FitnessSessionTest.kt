package ru.alexbur.fintess_manager.di

import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.client.request.post
import io.ktor.http.HttpHeaders
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import ru.alexbur.fintess_manager.common_presentation.mediators.PreferenceMediator
import ru.alexbur.fintess_manager.mock_api.mockApiClient
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class FitnessSessionTest {
    @Test
    fun loginAndRefreshSendTheSameUserAgentForOneInstallation() =
        runTest {
            val first = agentsFor("88d8367f-b2f8-47b6-bc85-d60e42743fe6")
            val second = agentsFor("d23d9fab-48ee-466c-a5a3-1d5c6b8d7434")

            assertEquals(2, first.size)
            assertEquals(2, second.size)
            assertEquals(first[0], first[1])
            assertEquals(second[0], second[1])
            assertNotEquals(first[0], second[0])
        }

    private suspend fun agentsFor(id: String): List<String> {
        val agents = mutableListOf<String>()
        val capture =
            createClientPlugin("CaptureUserAgent") {
                onRequest { request, _ ->
                    agents += requireNotNull(request.headers[HttpHeaders.UserAgent])
                }
            }
        val client =
            mockApiClient(Json, persistent = false) {
                install(FitnessSession) {
                    preferences =
                        object : PreferenceMediator {
                            override val installationId = id
                            override val accessToken = ""
                            override val refreshToken = ""

                            override fun saveTokens(
                                accessToken: String,
                                refreshToken: String,
                            ) = Unit
                        }
                    expiry = SessionExpiry()
                }
                install(capture)
            }
        return try {
            client.post("login/send-otp")
            client.post("login/refresh")
            agents
        } finally {
            client.close()
        }
    }
}
