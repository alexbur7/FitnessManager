package ru.alexbur.fintess_manager.feature.calendar.data.api

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import ru.alexbur.fintess_manager.feature.calendar.data.models.request.AppointmentsRequest
import ru.alexbur.fintess_manager.feature.calendar.data.models.request.CreateWorkoutsRequest
import ru.alexbur.fintess_manager.feature.calendar.data.models.response.AppointmentsResponse
import ru.alexbur.fintess_manager.feature.calendar.data.models.response.ClientOptionsResponse
import ru.alexbur.fintess_manager.feature.calendar.data.models.response.CreatedWorkoutsResponse

internal class CalendarApi(
    private val client: HttpClient,
) {
    suspend fun getAppointments(request: AppointmentsRequest): AppointmentsResponse =
        client
            .post("calendar/appointments") {
                contentType(ContentType.Application.Json)
                setBody(request)
            }.body()

    suspend fun clients(
        query: String,
        limit: Int,
        offset: Int,
    ): ClientOptionsResponse =
        client
            .get("relationships/clients") {
                parameter("query", query)
                parameter("limit", limit)
                parameter("offset", offset)
            }.body()

    suspend fun create(
        request: CreateWorkoutsRequest,
        idempotencyKey: String,
    ): CreatedWorkoutsResponse =
        client
            .post("calendar/appointments/create") {
                contentType(ContentType.Application.Json)
                header("Idempotency-Key", idempotencyKey)
                setBody(request)
            }.body()
}
