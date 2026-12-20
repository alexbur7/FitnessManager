package ru.alexbur.fintess_manager.mock_api

import io.ktor.http.Parameters
import io.ktor.http.decodeURLPart
import kotlinx.datetime.LocalDate
import kotlinx.datetime.periodUntil
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

internal fun Request.invite(): JsonObject {
    checkRole(ActiveRole.Trainer)
    return buildJsonObject {
        putJsonObject("invitation") {
            put("code", data.invitation.code)
            put("expires_on", data.invitation.expiresIso)
        }
    }
}

internal fun Request.renew(): JsonObject {
    checkRole(ActiveRole.Trainer)
    val code =
        generateSequence {
            "IP-" + List(4) { "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".random() }.joinToString("")
        }.first { it != data.invitation.code }
    data = data.copy(invitation = invitationFor(code, today))
    return invite()
}

private fun Request.validateInvitation() {
    checkRole(ActiveRole.Client)
    if (string("code").trim().uppercase() != data.invitation.code) {
        fail(404, "INVITATION_INVALID", "Неверный код приглашения")
    }
    if (today > LocalDate.parse(data.invitation.expiresIso)) {
        fail(410, "INVITATION_EXPIRED", "Срок действия кода истёк")
    }
    if (data.trainers.any { it.relationshipId == SHARED_ID }) {
        fail(409, "ALREADY_CONNECTED", "Тренер уже добавлен")
    }
}

internal fun Request.preview(): JsonObject {
    validateInvitation()
    return buildJsonObject {
        nameFields(data.trainer.displayName)
        put("specialty", "Силовые тренировки")
        put("experience_years", 5)
    }
}

internal fun Request.connect(): JsonObject {
    validateInvitation()
    data =
        data.copy(
            trainers = data.trainers + TrainerOption(SHARED_ID, data.trainer.displayName, 5, 0, today.toString()),
            clients =
                data.clients +
                    ClientOption(
                        SHARED_ID,
                        data.client.displayName,
                        5,
                        today.toString(),
                        data.client.birthday?.toString(),
                    ),
        )
    return buildJsonObject { put("relationships_id", SHARED_ID) }
}

private fun JsonObjectBuilder.nameFields(name: String) {
    put("first_name", name.substringBefore(' '))
    put("last_name", name.substringAfter(' '))
}

private fun Request.people(
    clients: Boolean,
    detail: Boolean,
) = if (clients) {
    data.clients.map { client ->
        buildJsonObject {
            put("relationships_id", client.relationshipId)
            nameFields(client.name)
            put("remaining_workouts", client.remainingWorkouts)
            when {
                client.remainingWorkouts <= 5 -> put("workouts_status", if (detail) "Пора предложить продление!" else "Мало")
                !detail && client.remainingWorkouts >= 20 -> put("workouts_status", "Новый")
            }
            if (detail) {
                val weight =
                    if (client.relationshipId == SHARED_ID) {
                        data.progress
                            ?.history
                            ?.lastOrNull()
                            ?.tenths
                    } else {
                        null
                    }
                put("weight_kg", (weight ?: 684) / 10.0)
                put("height_cm", 168)
                put("age", client.birthdayIso?.let { LocalDate.parse(it).periodUntil(today).years } ?: 29)
                put("client_since", client.sinceIso ?: "2026-03-01")
            }
        }
    }
} else {
    data.trainers.map { trainer ->
        buildJsonObject {
            put("relationships_id", trainer.relationshipId)
            nameFields(trainer.name)
            put("total_workouts", trainer.totalWorkouts)
            if (detail) {
                put("remaining_workouts", trainer.remainingWorkouts)
                put("trainer_since", trainer.sinceIso)
                if (trainer.remainingWorkouts <= 5) put("workouts_status", "Пора продлить!")
            }
        }
    }
}

internal fun Request.relationships(
    path: List<String>,
    query: Parameters,
): JsonObject {
    val collection = path.getOrNull(1) ?: missing()
    val clients =
        when (collection) {
            "clients" -> true
            "trainers" -> false
            else -> missing()
        }
    checkRole(if (clients) ActiveRole.Trainer else ActiveRole.Client)
    val people = people(clients, path.size > 2)
    if (path.size == 2) {
        val offset = query["offset"]?.toInt() ?: 0
        val limit = query["limit"]?.toInt() ?: 20
        if (offset < 0 || limit <= 0) invalid()
        val search = query["query"].orEmpty().trim()
        val matches =
            people.filter {
                val name = it.getValue("first_name").jsonPrimitive.content + " " + it.getValue("last_name").jsonPrimitive.content
                name.contains(search, ignoreCase = true)
            }
        return buildJsonObject {
            put("total", matches.size)
            put(collection, JsonArray(matches.drop(offset).take(limit)))
        }
    }
    val id = path[2].decodeURLPart()
    val person =
        people.find { it["relationships_id"] == JsonPrimitive(id) }
            ?: fail(404, "RELATIONSHIP_NOT_FOUND", "Связь не найдена")
    if (path.size == 3) return person
    if (path.size != 4 || path[3] != "trainings") missing()
    val date =
        query["date"]?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            ?: fail(400, "INVALID_DATE", "Проверьте дату")
    return buildJsonObject {
        putJsonArray("trainings") {
            data.workouts
                .filter { it.relationshipId == id && it.dateIso == date.toString() }
                .sortedBy { it.startTime }
                .forEach { workout ->
                    addJsonObject {
                        put("id", workout.id)
                        put("start_time", workout.startTime)
                        put("end_time", workout.endTime)
                        put("duration_minutes", 60)
                        put("title", workout.title)
                        put("status", if (workout.active) "ACTIVE" else "SOON")
                    }
                }
        }
    }
}
