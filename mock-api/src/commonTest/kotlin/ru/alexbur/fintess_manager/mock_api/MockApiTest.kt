package ru.alexbur.fintess_manager.mock_api

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.header
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.contentType
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import ru.alexbur.fintess_manager.network.domain.ErrorModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class MockApiTest {
    private var day = LocalDate(2026, 12, 13)
    private var saved: String? = null
    private var seconds = 0L
    private var token: String? = null
    private var previousProgress: String? = null

    private fun client() =
        MockBackend(
            read = { saved },
            write = { saved = it },
            previousProgress = { previousProgress },
            today = { day },
            now = { seconds },
        ).client(Json { ignoreUnknownKeys = true })

    private suspend fun <T> withClient(block: suspend (HttpClient) -> T): T {
        val http = client()
        return try {
            if (token == null) token = http.signIn()
            block(http)
        } finally {
            http.close()
        }
    }

    private suspend fun HttpClient.call(
        operation: String,
        payload: String? = null,
        key: String? = null,
        status: Int = 200,
    ): JsonObject {
        val response =
            request(operation.substringAfter(' ')) {
                method = HttpMethod.parse(operation.substringBefore(' '))
                if (!operation.startsWith("POST login/")) token?.let { bearerAuth(it) }
                key?.let { header("Idempotency-Key", it) }
                payload?.let {
                    contentType(ContentType.Application.Json)
                    setBody(Json.parseToJsonElement(it).jsonObject)
                }
            }
        assertEquals(status, response.status.value, operation)
        return response.body()
    }

    private suspend fun HttpClient.requestOtp(email: String) = call("POST login/get-otp", """{"email":"$email"}""").field("challenge_id")

    private suspend fun HttpClient.verifyOtp(
        id: String,
        otp: String,
        status: Int = 200,
    ) = call("POST login/send-otp", """{"challenge_id":"$id","otp":"$otp"}""", status = status)

    private suspend fun HttpClient.signIn() = verifyOtp(requestOtp(DEMO_EMAIL), "012345").field("access_token")

    @Test
    fun emailChallengeHasCooldownExpiryAndSingleUse() =
        runTest {
            val http = client()
            try {
                assertEquals("UNAUTHORIZED", assertFailsWith<ErrorModel> { http.call("GET me", status = 401) }.code)
                assertEquals(
                    "ValidationError",
                    assertFailsWith<ErrorModel> {
                        http.call("POST login/get-otp", """{"email":"bad..name@example.com"}""", status = 400)
                    }.code,
                )
                assertEquals(
                    "OTP_DELIVERY_FAILED",
                    assertFailsWith<ErrorModel> {
                        http.call("POST login/get-otp", """{"email":"delivery-failure@example.com"}""", status = 503)
                    }.code,
                )
                val first = http.call("POST login/get-otp", """{"email":" New@Example.com "}""")
                assertEquals(300, first.getValue("expires_in").jsonPrimitive.int)
                assertEquals(60, first.getValue("resend_after").jsonPrimitive.int)
                val oldId = first.field("challenge_id")
                assertEquals(
                    "OTP_RATE_LIMIT",
                    assertFailsWith<ErrorModel> {
                        http.call("POST login/get-otp", """{"email":"new@example.com"}""", status = 429)
                    }.code,
                )
                assertEquals("INVALID_OTP", assertFailsWith<ErrorModel> { http.verifyOtp(oldId, "012346", 400) }.code)
                repeat(3) { assertFailsWith<ErrorModel> { http.verifyOtp(oldId, "012346", 400) } }
                assertEquals("OTP_RATE_LIMIT", assertFailsWith<ErrorModel> { http.verifyOtp(oldId, "012346", 429) }.code)
                assertEquals("OTP_RATE_LIMIT", assertFailsWith<ErrorModel> { http.verifyOtp(oldId, "012345", 429) }.code)
                seconds = 60
                val id = http.requestOtp("new@example.com")
                assertNotEquals(oldId, id)
                assertEquals("OTP_EXPIRED", assertFailsWith<ErrorModel> { http.verifyOtp(oldId, "012345", 400) }.code)
                assertEquals("ValidationError", assertFailsWith<ErrorModel> { http.verifyOtp(id, "１２３４５６", 400) }.code)
                token = http.verifyOtp(id, "012345").field("access_token")
                val account = http.call("GET me")
                assertEquals("new@example.com", account.field("email"))
                assertFalse("birth_date" in account)
                assertEquals(JsonNull, account["active_role"])
                assertEquals("OTP_EXPIRED", assertFailsWith<ErrorModel> { http.verifyOtp(id, "012345", 400) }.code)
                assertEquals(
                    "OTP_RATE_LIMIT",
                    assertFailsWith<ErrorModel> {
                        http.call("POST login/get-otp", """{"email":"new@example.com"}""", status = 429)
                    }.code,
                )
                seconds = 3610
                val expired = http.requestOtp("new@example.com")
                seconds += 300
                assertEquals("OTP_EXPIRED", assertFailsWith<ErrorModel> { http.verifyOtp(expired, "012345", 400) }.code)
            } finally {
                http.close()
            }
        }

    @Test
    fun resendQuotaFreesOneSlotWhenTheOldestRequestLeavesTheWindow() =
        runTest {
            val http = client()
            try {
                val email = "quota@example.com"
                for (requestTime in listOf(0L, 60L, 120L, 180L, 240L)) {
                    seconds = requestTime
                    http.requestOtp(email)
                }

                seconds = 3599
                assertEquals(
                    "OTP_RATE_LIMIT",
                    assertFailsWith<ErrorModel> {
                        http.call("POST login/get-otp", """{"email":" Quota@EXAMPLE.COM "}""", status = 429)
                    }.code,
                )
                http.requestOtp("other@example.com")

                seconds = 3600
                http.requestOtp(email)
                seconds = 3659
                assertEquals(
                    "OTP_RATE_LIMIT",
                    assertFailsWith<ErrorModel> {
                        http.call("POST login/get-otp", """{"email":"$email"}""", status = 429)
                    }.code,
                )
                seconds = 3660
                val latestId = http.requestOtp(email)
                token = http.verifyOtp(latestId, "012345").field("access_token")
                assertEquals(email, http.call("GET me").field("email"))
            } finally {
                http.close()
            }
        }

    @Test
    fun newAccountWithoutBirthdayCanConnectAndReadTheClientCard() =
        runTest {
            val http = client()
            try {
                token = http.verifyOtp(http.requestOtp("new-client@example.com"), "012345").field("access_token")
                assertFalse("birth_date" in http.call("GET me"))
                http.role("client")
                val id = http.call("POST relationships/trainers", link, key = "new-client").field("relationships_id")
                http.role("trainer")
                assertEquals(id, http.call("GET relationships/clients/$id").field("relationships_id"))
                assertTrue(http.call("GET relationships/clients/$id/trainings?date=$day").rows("trainings").isEmpty())
            } finally {
                http.close()
            }
        }

    private suspend fun HttpClient.role(role: String) = call("PATCH me", """{"active_role":"$role"}""")

    private fun JsonObject.field(key: String) = getValue(key).jsonPrimitive.content

    private fun JsonObject.rows(key: String) = getValue(key).jsonArray.map { it.jsonObject }

    private fun JsonObject.code() = getValue("invitation").jsonObject.field("code")

    private val link = """{"code":"ip-7x4k"}"""

    @Test
    fun profileIsAtomicAndRoleIsEnforcedAfterRestart() =
        runTest {
            withClient { http ->
                assertEquals(JsonNull, http.call("GET me")["active_role"])
                http.role("trainer")
                val profile = http.call("PATCH me", """{"notifications_enabled":false}""")
                assertFalse(profile.getValue("notifications_enabled").jsonPrimitive.boolean)
                val failure =
                    assertFailsWith<ErrorModel> {
                        http.call("PATCH me", """{"active_role":"client","birth_date":"2025-02-29"}""", status = 422)
                    }
                assertEquals("INVALID_BIRTH_DATE", failure.code)
                assertEquals(profile, http.call("GET me"))
            }
            withClient { http ->
                assertEquals("trainer", http.call("GET me").field("active_role"))
                assertFailsWith<ErrorModel> { http.call("GET progress", status = 403) }
                assertFailsWith<ErrorModel> { http.call("GET unknown", status = 404) }
            }
        }

    @Test
    fun upgradeImportsExistingAccountAndMeasurementsOnlyOnce() =
        runTest {
            saved = """
            {"role":"Client","clients":[],"trainers":[],"workouts":[],
             "client":{"fullName":"Орлов Юрий"},
             "invitation":{"code":"IP-1234","expiresIso":"2026-12-19"}}
        """
            previousProgress = """
            {"goalTenths":710,"workouts":3,"history":[{"date":"2026-12-13","tenths":800}]}
        """
            withClient { http ->
                assertEquals("Орлов Юрий", http.call("GET me").field("full_name"))
                assertTrue(http.call("GET relationships/trainers").rows("trainers").isEmpty())
                assertEquals(
                    "800",
                    http
                        .call("GET progress")
                        .rows("history")
                        .single()
                        .field("tenths"),
                )
                http.call("PUT progress/weight/$day", """{"tenths":802}""")
            }
            withClient { http ->
                assertEquals(
                    "802",
                    http
                        .call("GET progress")
                        .rows("history")
                        .single()
                        .field("tenths"),
                )
            }
        }

    @Test
    fun paginationFiltersBeforeApplyingOffset() =
        runTest {
            withClient { http ->
                http.role("trainer")
                val page = http.call("GET relationships/clients?offset=1&limit=1")
                assertEquals("4", page.field("total"))
                assertEquals("c2", page.rows("clients").single().field("relationships_id"))
                val result = http.call("GET relationships/clients?query=КОЗЛ&offset=1&limit=1")
                assertEquals("1", result.field("total"))
                assertTrue(result.rows("clients").isEmpty())
            }
        }

    @Test
    fun invitationRenewalAndExpiration() =
        runTest {
            withClient { http ->
                http.role("trainer")
                val path = "POST relationships/invitations"
                val old = http.call("GET relationships/invitations/current").code()
                assertFailsWith<ErrorModel> { http.call(path, "{}", status = 400) }
                val code = http.call(path, "{}", "key").code()
                assertNotEquals(old, code)
                assertEquals(code, http.call(path, "{}", "key").code())
                http.role("client")
                val preview = "POST relationships/invitations/preview"
                assertFailsWith<ErrorModel> { http.call(preview, link, status = 404) }
                day = LocalDate(2026, 12, 19)
                val body = """{"code":"$code"}"""
                assertTrue(http.call(preview, body).field("first_name").isNotBlank())
                day = LocalDate(2026, 12, 20)
                assertFailsWith<ErrorModel> { http.call("POST relationships/trainers", body, "connect", 410) }
            }
        }

    private fun workout(
        id: String,
        time: String,
    ) = """
        {"relationships_id":"$id","dates":["2026-12-12","2026-12-13"],
         "title":"Бег","start_time":"$time","duration_minutes":60,"time_zone":"Europe/Moscow"}
    """

    private suspend fun HttpClient.week(role: String) =
        call(
            "POST calendar/appointments",
            """
        {"role":"$role","start_date":"2026-12-07","end_date":"2026-12-13","time_zone":"Europe/Moscow"}
    """,
        ).rows("appointments")

    @Test
    fun sharedWorkoutIsAtomicAndIdempotentAcrossBothSchedulesAndDetails() =
        runTest {
            val path = "POST calendar/appointments/create"
            val id =
                withClient { http ->
                    http.role("client")
                    val connected = http.call("POST relationships/trainers", link, "link")
                    assertEquals(connected, http.call("POST relationships/trainers", link, "link"))
                    assertFailsWith<ErrorModel> { http.call("POST relationships/trainers", link, "new", 409) }
                    val id = connected.field("relationships_id")
                    assertFailsWith<ErrorModel> { http.call(path, workout(id, "17:15"), "key", 403) }
                    http.role("trainer")
                    val before = http.week("trainer")
                    for (time in listOf("08:30", "16:30")) {
                        val conflict = assertFailsWith<ErrorModel> { http.call(path, workout(id, time), "key", 409) }
                        assertEquals("TIME_CONFLICT", conflict.code)
                        assertEquals(before, http.week("trainer"))
                    }
                    http.call(path, workout(id, "17:15"), "key")
                    id
                }
            withClient { http ->
                val replay = http.call(path, workout(id, "17:15"), "key")
                val conflict = assertFailsWith<ErrorModel> { http.call(path, workout(id, "18:15"), "key", 409) }
                assertEquals("IDEMPOTENCY_CONFLICT", conflict.code)
                val shared = http.week("trainer").filter { it.field("relationships_id") == id }
                assertEquals(2, shared.size)
                assertEquals(replay.getValue("appointment_ids").jsonArray.toList(), shared.map { it["id"] })
                val detail = http.call("GET relationships/clients/$id/trainings?date=$day").rows("trainings").single()
                assertEquals("18:15", detail.field("end_time"))
                http.role("client")
                assertEquals(shared, http.week("client").filter { it.field("relationships_id") == id })
                assertEquals(detail, http.call("GET relationships/trainers/$id/trainings?date=$day").rows("trainings").single())
                http.role("trainer")
                seconds += 86_401
                assertFailsWith<ErrorModel> { http.call(path, workout(id, "17:15"), "key", 409) }
            }
        }

    @Test
    fun weightAndProfileChangesAreVisibleInBothCards() =
        runTest {
            withClient { http ->
                http.role("client")
                val id = http.call("POST relationships/trainers", link, "link").field("relationships_id")
                http.call("PATCH me", """{"full_name":"Орлов Юрий"}""")
                val path = "PUT progress/weight/$day"
                http.call(path, """{"tenths":811}""")
                val saved = http.call(path, """{"tenths":806}""")
                assertEquals(saved, http.call("GET progress"))
                assertEquals("806", saved.rows("history").single { it.field("date") == day.toString() }.field("tenths"))
                http.role("trainer")
                val card = http.call("GET relationships/clients/$id")
                assertEquals("80.6", card.field("weight_kg"))
                assertEquals("Орлов", card.field("last_name"))
                http.call("PATCH me", """{"full_name":"Смирнова Ольга"}""")
                http.role("client")
                assertEquals("Ольга", http.call("GET relationships/trainers/$id").field("first_name"))
            }
        }
}
