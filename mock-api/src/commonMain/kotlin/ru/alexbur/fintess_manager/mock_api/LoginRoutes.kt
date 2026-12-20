package ru.alexbur.fintess_manager.mock_api

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

internal const val DEMO_EMAIL = "demo@example.com"
private const val DEMO_OTP = "012345"
private const val RESEND_AFTER = 60
private const val EXPIRES_IN = 300
private const val MAX_ATTEMPTS = 5
private val emailPattern = Regex("""[^\s@]+@[^\s@.]+(?:\.[^\s@.]+)+""")
private val challengePattern = Regex("[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}", RegexOption.IGNORE_CASE)

internal fun invalidLogin(): Nothing = fail(400, "ValidationError", "Проверьте параметры запроса")

@OptIn(ExperimentalUuidApi::class)
internal class MockLogin {
    private data class Challenge(val id: String, val issuedAt: Long, var attempts: Int = 0)

    private val challenges = mutableMapOf<String, Challenge>()

    fun request(body: JsonObject, now: Long): JsonObject {
        if (body.keys != setOf("email")) invalidLogin()
        val email = body.text("email").trim().lowercase()
        if (email.length > 254 || !emailPattern.matches(email)) invalidLogin()
        challenges.entries.removeAll { now - it.value.issuedAt >= EXPIRES_IN }
        if (challenges[email]?.let { now - it.issuedAt < RESEND_AFTER } == true) rateLimited()
        val challenge = Challenge(Uuid.random().toString(), now)
        challenges[email] = challenge
        return buildJsonObject {
            put("challenge_id", challenge.id)
            put("expires_in", EXPIRES_IN)
            put("resend_after", RESEND_AFTER)
        }
    }

    fun verify(body: JsonObject, now: Long): Pair<String, String> {
        if (body.keys != setOf("challenge_id", "otp")) invalidLogin()
        val id = body.text("challenge_id")
        val otp = body.text("otp")
        if (!challengePattern.matches(id) || otp.length != 6 || !otp.all { it in '0'..'9' }) invalidLogin()
        val (email, challenge) = challenges.entries.firstOrNull { it.value.id.equals(id, ignoreCase = true) }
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

    private fun JsonObject.text(key: String): String =
        (this[key] as? JsonPrimitive)?.takeIf { it.isString }?.content ?: invalidLogin()

    private fun rateLimited(): Nothing = fail(429, "OTP_RATE_LIMIT", "Слишком много попыток")
}
