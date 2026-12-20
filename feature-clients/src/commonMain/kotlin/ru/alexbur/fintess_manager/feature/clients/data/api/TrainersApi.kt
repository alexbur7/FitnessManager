package ru.alexbur.fintess_manager.feature.clients.data.api

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.http.encodeURLPathPart
import ru.alexbur.fintess_manager.feature.clients.data.models.response.ClientTrainingsResponse
import ru.alexbur.fintess_manager.feature.clients.data.models.response.TrainerDetailResponse
import ru.alexbur.fintess_manager.feature.clients.data.models.response.TrainersResponse

internal class TrainersApi(
    private val client: HttpClient,
) {
    suspend fun getTrainers(
        limit: Int,
        offset: Int,
        query: String,
    ): TrainersResponse =
        client
            .get("relationships/trainers") {
                parameter("limit", limit)
                parameter("offset", offset)
                if (query.isNotBlank()) parameter("query", query)
            }.body()

    suspend fun getDetail(relationshipId: String): TrainerDetailResponse =
        client.get("relationships/trainers/${relationshipId.encodeURLPathPart()}").body()

    suspend fun getTrainings(
        relationshipId: String,
        date: String,
    ): ClientTrainingsResponse =
        client
            .get("relationships/trainers/${relationshipId.encodeURLPathPart()}/trainings") {
                parameter("date", date)
            }.body()
}
