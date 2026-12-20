package ru.alexbur.fintess_manager.mock_api

import com.russhwolf.settings.Settings
import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpRequestData
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import ru.alexbur.fintess_manager.network.di.configureApi

// Keep the previous demo's data on upgrade. Only the mock transport accesses these keys.
fun mockApiClient(
    json: Json,
    persistent: Boolean = true,
    configure: HttpClientConfig<*>.() -> Unit = {},
): HttpClient {
    if (!persistent) return MockBackend().client(json, configure)
    val settings = Settings()
    return MockBackend(
        read = { settings.getStringOrNull("demo.fitness.v1") },
        write = { settings.putString("demo.fitness.v1", it) },
        previousProgress = { settings.getStringOrNull("progress.demo.v1") },
    ).client(json, configure)
}

internal class MockBackend(
    private val read: () -> String? = { null },
    private val write: (String) -> Unit = {},
    private val previousProgress: () -> String? = { null },
    private val today: () -> LocalDate = { Clock.System.todayIn(TimeZone.currentSystemDefault()) },
    private val now: () -> Long = { Clock.System.now().epochSeconds },
) {
    private val mutex = Mutex()
    private var snapshot: Snapshot? = null
    private val login = MockLogin()

    fun client(
        json: Json,
        configure: HttpClientConfig<*>.() -> Unit = {},
    ) = HttpClient(MockEngine) {
        configureApi(json, "https://fitness.invalid/")
        configure()
        engine {
            addHandler { request ->
                val (status, result) =
                    try {
                        val bytes = request.body.toByteArray()
                        val data = mutex.withLock { handle(request, bytes.decodeToString()) }
                        200 to buildJsonObject { put("data", data) }
                    } catch (e: ApiFailure) {
                        e.status to errorPayload(e.code, e.message)
                    } catch (_: IllegalArgumentException) {
                        400 to errorPayload("INVALID_REQUEST", "Проверьте параметры запроса")
                    }
                respond(
                    result.toString(),
                    HttpStatusCode.fromValue(status),
                    headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                )
            }
        }
    }

    private fun load(day: LocalDate): Snapshot {
        val existing = read()?.let { Json.decodeFromString<Snapshot>(it) } ?: initialData(day)
        if (existing.progress != null) return existing
        val progress = previousProgress()?.let { Json.decodeFromString<Progress>(it) } ?: initialProgress(day)
        return existing.copy(progress = progress).also { write(Json.encodeToString(it)) }
    }

    private fun handle(
        request: HttpRequestData,
        raw: String,
    ): JsonObject {
        val day = today()
        val state = snapshot ?: load(day).also { snapshot = it }
        val path = request.url.encodedPath.trim('/')
        val operation = "${request.method.value} $path"
        if (operation == "POST login/get-otp" || operation == "POST login/send-otp") {
            val input = runCatching { Json.parseToJsonElement(raw) as JsonObject }.getOrElse { invalidLogin() }
            if (request.body.contentType?.match(ContentType.Application.Json) != true) invalidLogin()
            if (operation == "POST login/get-otp") return login.request(input, now())
            val (email, token) = login.verify(input, now())
            val profile =
                when {
                    state.email == email -> {
                        state
                    }

                    email == DEMO_EMAIL && state.email == null -> {
                        state
                    }

                    email == DEMO_EMAIL -> {
                        initialData(day).copy(progress = initialProgress(day))
                    }

                    else -> {
                        initialData(day).copy(
                            trainer = LocalProfile("", null),
                            client = LocalProfile("", null),
                            progress = initialProgress(day),
                        )
                    }
                }
            val next = profile.copy(email = email, accessToken = token, refreshToken = "mock-refresh-$token")
            write(Json.encodeToString(next))
            snapshot = next
            return buildJsonObject {
                put("access_token", token)
                put("refresh_token", next.refreshToken)
            }
        }
        if (operation == "POST login/refresh") {
            if (state.refreshToken == null || request.headers[HttpHeaders.Authorization] != "Bearer ${state.refreshToken}") {
                fail(401, "UNAUTHORIZED", "Войдите в аккаунт")
            }
            val updated = state.copy(accessToken = login.accessToken())
            write(Json.encodeToString(updated))
            snapshot = updated
            return buildJsonObject { put("access_token", updated.accessToken) }
        }
        if (state.accessToken == null || request.headers[HttpHeaders.Authorization] != "Bearer ${state.accessToken}") {
            fail(401, "UNAUTHORIZED", "Войдите в аккаунт")
        }
        val body =
            if (raw.isBlank()) {
                buildJsonObject {}
            } else {
                if (request.body.contentType?.match(ContentType.Application.Json) != true) {
                    fail(415, "INVALID_CONTENT_TYPE", "Ожидается JSON")
                }
                Json.parseToJsonElement(raw) as? JsonObject ?: invalid()
            }
        val idempotent =
            operation in
                setOf(
                    "POST calendar/appointments/create",
                    "POST relationships/invitations",
                    "POST relationships/trainers",
                )
        val key =
            if (idempotent) {
                val token =
                    request.headers["Idempotency-Key"]?.takeIf { it.isNotBlank() }
                        ?: fail(400, "MISSING_IDEMPOTENCY_KEY", "Не указан ключ запроса")
                "${state.role}:$operation:$token"
            } else {
                null
            }
        val timestamp = now()
        state.receipts[key]?.takeIf { it.expiresAt > timestamp }?.let {
            if (it.request != body) fail(409, "IDEMPOTENCY_CONFLICT", "Ключ запроса уже использован")
            return it.response
        }
        val api = Request(state, day, body)
        val result =
            when (operation) {
                "GET me" -> {
                    api.profile()
                }

                "PATCH me" -> {
                    api.patchProfile()
                }

                "POST calendar/appointments" -> {
                    api.week()
                }

                "POST calendar/appointments/create" -> {
                    api.create()
                }

                "GET progress" -> {
                    api.progress()
                }

                "GET relationships/invitations/current" -> {
                    api.invite()
                }

                "POST relationships/invitations" -> {
                    api.renew()
                }

                "POST relationships/invitations/preview" -> {
                    api.preview()
                }

                "POST relationships/trainers" -> {
                    api.connect()
                }

                else -> {
                    when {
                        operation.startsWith("GET relationships/") -> api.relationships(path.split('/'), request.url.parameters)
                        operation.startsWith("PUT progress/weight/") -> api.recordWeight(path.removePrefix("progress/weight/"))
                        else -> missing()
                    }
                }
            }
        if (api.data !== state) {
            val next =
                if (key == null) {
                    api.data
                } else {
                    val receipts = state.receipts.filterValues { it.expiresAt > timestamp }
                    api.data.copy(receipts = receipts + (key to Receipt(body, result, timestamp + 86_400)))
                }
            write(Json.encodeToString(next))
            snapshot = next
        }
        return result
    }
}

internal class Request(
    var data: Snapshot,
    val today: LocalDate,
    val body: JsonObject,
) {
    fun checkRole(role: ActiveRole) {
        if (data.role != role) fail(403, "ROLE_FORBIDDEN", "Эта операция недоступна в выбранной роли")
    }

    fun string(key: String) = (body[key] as? JsonPrimitive)?.takeIf { it.isString }?.content ?: invalid()

    fun integer(key: String) = (body[key] as? JsonPrimitive)?.takeUnless { it.isString }?.intOrNull ?: invalid()
}

private class ApiFailure(
    val status: Int,
    val code: String,
    override val message: String,
) : Exception(message)

internal fun fail(
    status: Int,
    code: String,
    message: String,
): Nothing = throw ApiFailure(status, code, message)

internal fun invalid(): Nothing = fail(400, "INVALID_REQUEST", "Проверьте параметры запроса")

internal fun missing(): Nothing = fail(404, "NOT_FOUND", "Метод не найден")

private fun errorPayload(
    code: String,
    message: String,
) = buildJsonObject {
    putJsonObject("error") {
        put("code", code)
        put("message", message)
    }
}
