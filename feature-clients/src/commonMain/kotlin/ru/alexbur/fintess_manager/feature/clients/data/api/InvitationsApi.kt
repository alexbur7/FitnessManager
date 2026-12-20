package ru.alexbur.fintess_manager.feature.clients.data.api

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import ru.alexbur.fintess_manager.feature.clients.data.models.request.CreateInvitationRequest
import ru.alexbur.fintess_manager.feature.clients.data.models.request.InvitationCodeRequest
import ru.alexbur.fintess_manager.feature.clients.data.models.response.ConnectionResponse
import ru.alexbur.fintess_manager.feature.clients.data.models.response.InvitationResponse
import ru.alexbur.fintess_manager.feature.clients.data.models.response.TrainerPreviewResponse

internal class InvitationsApi(
    private val client: HttpClient,
) {
    suspend fun current(): InvitationResponse = client.get("relationships/invitations/current").body()

    suspend fun create(key: String): InvitationResponse =
        client
            .post("relationships/invitations") {
                contentType(ContentType.Application.Json)
                header("Idempotency-Key", key)
                setBody(CreateInvitationRequest)
            }.body()

    suspend fun preview(code: String): TrainerPreviewResponse =
        client
            .post("relationships/invitations/preview") {
                contentType(ContentType.Application.Json)
                setBody(InvitationCodeRequest(code))
            }.body()

    suspend fun connect(
        code: String,
        key: String,
    ): ConnectionResponse =
        client
            .post("relationships/trainers") {
                contentType(ContentType.Application.Json)
                header("Idempotency-Key", key)
                setBody(InvitationCodeRequest(code))
            }.body()
}
