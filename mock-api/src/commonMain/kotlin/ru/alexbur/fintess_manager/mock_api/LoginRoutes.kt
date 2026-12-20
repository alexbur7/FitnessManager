package ru.alexbur.fintess_manager.mock_api

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import ru.alexbur.fintess_manager.network.domain.isLoginEmail
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

internal const val DEMO_EMAIL = "demo@example.com"
private const val DEMO_OTP = "012345"
private const val RESEND_AFTER = 60
private const val EXPIRES_IN = 300
private const val MAX_ATTEMPTS = 5
private const val SEND_WINDOW = 3_600
private const val MAX_SENDS_PER_WINDOW = 5
private val challengePattern = Regex("[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}", RegexOption.IGNORE_CASE)

internal fun invalidLogin(): Nothing = fail(400, "ValidationError", "Проверьте параметры запроса")

@OptIn(ExperimentalUuidApi::class)
internal class MockLogin {
    private data class Challenge(
        val id: String,
        val issuedAt: Long,
        var attempts: Int = 0,
    )

    private val challenges = mutableMapOf<String, Challenge>()
    private val sendHistory = mutableMapOf<String, List<Long>>()

    fun request(
        body: JsonObject,
        now: Long,
    ): JsonObject {
        if (body.keys != setOf("email")) invalidLogin()
        val email = body.text("email").trim().lowercase()
        if (!isLoginEmail(email)) invalidLogin()
        challenges.entries.removeAll { now - it.value.issuedAt >= EXPIRES_IN }
        sendHistory.entries.removeAll { now - it.value.last() >= SEND_WINDOW }
        val sent = sendHistory[email].orEmpty().filter { now - it < SEND_WINDOW }
        if (sent.size >= MAX_SENDS_PER_WINDOW || sent.lastOrNull()?.let { now - it < RESEND_AFTER } == true) rateLimited()
        sendHistory[email] = sent + now
        challenges.remove(email)
        if (email == "delivery-failure@example.com") fail(503, "OTP_DELIVERY_FAILED", "Не удалось отправить письмо")
        val challenge = Challenge(Uuid.random().toString(), now)
        challenges[email] = challenge
        return buildJsonObject {
            put("challenge_id", challenge.id)
            put("expires_in", EXPIRES_IN)
            put("resend_after", RESEND_AFTER)
        }
    }

    fun verify(
        body: JsonObject,
        now: Long,
    ): Pair<String, String> {
        if (body.keys != setOf("challenge_id", "otp")) invalidLogin()
        val id = body.text("challenge_id")
        val otp = body.text("otp")
        if (!challengePattern.matches(id) || otp.length != 6 || !otp.all { it in '0'..'9' }) invalidLogin()
        val (email, challenge) =
            challenges.entries
                .firstOrNull { it.value.id.equals(id, ignoreCase = true) }
                ?.takeIf { now - it.value.issuedAt < EXPIRES_IN }
                ?: fail(400, "OTP_EXPIRED", "Запросите новый код")
        if (challenge.attempts >= MAX_ATTEMPTS) rateLimited()
        if (otp != DEMO_OTP) {
            challenge.attempts++
            if (challenge.attempts == MAX_ATTEMPTS) rateLimited()
            fail(400, "INVALID_OTP", "Неверный код")
        }
        challenges.remove(email)
        return email to accessToken()
    }

    fun accessToken() = "mock-${Uuid.random()}"

    private fun JsonObject.text(key: String): String = (this[key] as? JsonPrimitive)?.takeIf { it.isString }?.content ?: invalidLogin()

    private fun rateLimited(): Nothing = fail(429, "OTP_RATE_LIMIT", "Слишком много попыток")
}
