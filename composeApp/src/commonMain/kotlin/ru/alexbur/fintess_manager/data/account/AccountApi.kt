package ru.alexbur.fintess_manager.data.account

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.patch
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class AccountResponse(
    val id: String,
    @SerialName("full_name") val fullName: String,
    val email: String,
    @SerialName("birth_date") val birthDate: String? = null,
    val roles: List<String>,
    @SerialName("active_role") val activeRole: String? = null,
    @SerialName("notifications_enabled") val notifications: Boolean,
    @SerialName("time_zone") val timeZone: String,
)

@Serializable
internal data class AccountPatch(
    @SerialName("active_role") val role: String? = null,
    @SerialName("full_name") val fullName: String? = null,
    @SerialName("birth_date") val birthDate: String? = null,
    @SerialName("notifications_enabled") val notifications: Boolean? = null,
)

internal class AccountApi(
    private val client: HttpClient,
) {
    suspend fun load(): AccountResponse = client.get("me").body()

    suspend fun update(request: AccountPatch): AccountResponse =
        client
            .patch("me") {
                contentType(ContentType.Application.Json)
                setBody(request)
            }.body()
}
