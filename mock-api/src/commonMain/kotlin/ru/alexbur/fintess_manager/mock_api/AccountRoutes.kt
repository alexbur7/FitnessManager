package ru.alexbur.fintess_manager.mock_api

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

private val Snapshot.person get() = if (email == DEMO_EMAIL && role == ActiveRole.Client) client else trainer

internal fun Request.profile() =
    buildJsonObject {
        val client = data.role == ActiveRole.Client
        put(
            "id",
            if (data.email != DEMO_EMAIL) {
                "mock-account"
            } else if (client) {
                "demo-client"
            } else {
                "demo-trainer"
            },
        )
        put("full_name", data.person.fullName)
        put("email", data.email)
        data.person.birthday?.let { put("birth_date", it.toString()) }
        putJsonArray("roles") {
            add("trainer")
            add("client")
        }
        put("active_role", data.role?.name?.lowercase())
        put("notifications_enabled", data.person.notifications)
        put("time_zone", TimeZone.currentSystemDefault().id)
    }

internal fun Request.patchProfile(): JsonObject {
    if (body.isEmpty() || body.keys.any { it !in setOf("active_role", "full_name", "birth_date", "notifications_enabled") }) {
        invalid()
    }
    val role =
        when (if ("active_role" in body) string("active_role") else null) {
            null -> data.role
            "trainer" -> ActiveRole.Trainer
            "client" -> ActiveRole.Client
            else -> fail(403, "ROLE_UNAVAILABLE", "Роль недоступна")
        }
    val old = data.copy(role = role).person
    val name = if ("full_name" in body) string("full_name").trim().replace(Regex("""\s+"""), " ") else old.fullName
    if ("full_name" in body && (' ' !in name || name.length > 100)) fail(422, "INVALID_FULL_NAME", "Укажите фамилию и имя")
    val birthday =
        if ("birth_date" in body) {
            runCatching { LocalDate.parse(string("birth_date")) }
                .getOrNull()
                ?.takeIf { it.year >= 1900 && it <= today }
                ?: fail(422, "INVALID_BIRTH_DATE", "Недопустимая дата рождения")
        } else {
            old.birthday
        }
    val notifications =
        body["notifications_enabled"]?.let {
            (it as? JsonPrimitive)?.takeUnless { value -> value.isString }?.booleanOrNull
                ?: fail(422, "INVALID_PREFERENCE", "Проверьте настройку уведомлений")
        } ?: old.notifications
    val person = LocalProfile(name, birthday, notifications)
    data =
        if (data.email == DEMO_EMAIL && role == ActiveRole.Client) {
            data.copy(role = role, client = person)
        } else {
            data.copy(role = role, trainer = person)
        }
    if (data.email != DEMO_EMAIL) return profile()
    data =
        data.copy(
            clients =
                data.clients.map {
                    if (it.relationshipId != SHARED_ID) {
                        it
                    } else {
                        it.copy(
                            name = data.client.displayName,
                            sinceIso = data.trainers.find { row -> row.relationshipId == SHARED_ID }?.sinceIso,
                            birthdayIso = data.client.birthday?.toString(),
                        )
                    }
                },
            trainers =
                data.trainers.map {
                    if (it.relationshipId == SHARED_ID) it.copy(name = data.trainer.displayName) else it
                },
            workouts =
                data.workouts.map {
                    if (it.relationshipId == SHARED_ID) {
                        it.copy(
                            clientName = data.client.displayName,
                            trainerName = data.trainer.displayName,
                        )
                    } else {
                        it
                    }
                },
        )
    return profile()
}

internal fun Request.progress(): JsonObject {
    checkRole(ActiveRole.Client)
    val progress = checkNotNull(data.progress)
    return buildJsonObject {
        put("goal_tenths", progress.goalTenths)
        put("workouts", progress.workouts)
        putJsonArray("history") {
            progress.history.forEach {
                addJsonObject {
                    put("date", it.date.toString())
                    put("tenths", it.tenths)
                }
            }
        }
    }
}

internal fun Request.recordWeight(date: String): JsonObject {
    checkRole(ActiveRole.Client)
    val day = LocalDate.parse(date)
    val value = integer("tenths")
    if (value !in 1..9999 || day > today) fail(422, "INVALID_MEASUREMENT", "Проверьте дату и вес")
    val progress = checkNotNull(data.progress)
    val updated = progress.history.filterNot { it.date == day } + Measurement(day, value)
    data = data.copy(progress = progress.copy(history = updated.sortedBy { it.date }))
    return progress()
}
