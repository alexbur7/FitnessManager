package ru.alexbur.fintess_manager.feature.progress.data

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

internal class ProgressApi(
    private val client: HttpClient,
) {
    suspend fun getProgress(): ProgressResponse = client.get("progress").body()

    suspend fun putWeight(
        date: String,
        request: WeightRequest,
    ): ProgressResponse =
        client
            .put("progress/weight/$date") {
                contentType(ContentType.Application.Json)
                setBody(request)
            }.body()
}

@Serializable
internal data class ProgressResponse(
    @SerialName("goal_tenths") val goalTenths: Int?,
    @SerialName("workouts") val workouts: Int,
    @SerialName("history") val history: List<WeightResponse>,
)

@Serializable
internal data class WeightResponse(
    @SerialName("date") val date: String,
    @SerialName("tenths") val tenths: Int,
)

@Serializable
internal data class WeightRequest(
    @SerialName("tenths") val tenths: Int,
)
