package ru.alexbur.fintess_manager.mock_api

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

private fun invalidAppointment(): Nothing = fail(422, "INVALID_APPOINTMENT", "Проверьте дни недели, название и время тренировки")

internal fun Request.week(): JsonObject {
    val trainer =
        when (string("role")) {
            "trainer" -> true
            "client" -> false
            else -> invalid()
        }
    checkRole(if (trainer) ActiveRole.Trainer else ActiveRole.Client)
    TimeZone.of(string("time_zone"))
    val first = LocalDate.parse(string("start_date"))
    val last = LocalDate.parse(string("end_date"))
    if (first > last) invalid()
    val ids = if (trainer) data.clients.map { it.relationshipId } else data.trainers.map { it.relationshipId }
    return buildJsonObject {
        putJsonArray("appointments") {
            data.workouts.forEach { workout ->
                val date = LocalDate.parse(workout.dateIso)
                if (workout.relationshipId in ids && date in first..last) {
                    addJsonObject {
                        put("id", workout.id)
                        put("relationships_id", workout.relationshipId)
                        put("date", workout.dateIso)
                        put("day_number", date.dayOfMonth)
                        put("time", workout.startTime)
                        put("duration", workout.endTime)
                        put("title", workout.title)
                        put("client_name", workout.clientName)
                        put("trainer_name", workout.trainerName)
                        put("status", if (workout.active) "ACTIVE" else "SOON")
                    }
                }
            }
        }
    }
}

internal fun Request.create(): JsonObject {
    checkRole(ActiveRole.Trainer)
    val relationshipId = string("relationships_id")
    val client =
        data.clients.find { it.relationshipId == relationshipId }
            ?: fail(404, "RELATIONSHIP_NOT_FOUND", "Выберите клиента")
    val title = string("title").trim()
    val startTime = string("start_time")
    TimeZone.of(string("time_zone"))
    val start = LocalTime.parse(startTime)
    val dates =
        (body["dates"] as? JsonArray)?.map {
            LocalDate.parse((it as? JsonPrimitive)?.content ?: invalid())
        } ?: invalid()
    if (title.isBlank() || start.hour >= 23 || startTime.length != 5 || integer("duration_minutes") != 60 ||
        dates.size !in 1..7 || dates.distinct().size != dates.size ||
        dates.map { it.toEpochDays() - it.dayOfWeek.ordinal }.distinct().size != 1
    ) {
        invalidAppointment()
    }
    val endTime = LocalTime(start.hour + 1, start.minute).toString().take(5)
    val involved = data.clients.map { it.relationshipId }.toMutableSet()
    if (relationshipId == SHARED_ID) involved.addAll(data.trainers.map { it.relationshipId })
    val days = dates.map { it.toString() }
    data.workouts
        .firstOrNull {
            it.dateIso in days && it.startTime < endTime && it.endTime > startTime && it.relationshipId in involved
        }?.let { fail(409, "TIME_CONFLICT", "Время занято ${it.dateIso} в ${it.startTime}") }
    val lastId = data.workouts.maxOfOrNull { it.id } ?: 0L
    val added =
        days.mapIndexed { index, day ->
            LocalWorkout(
                lastId + index + 1,
                relationshipId,
                day,
                startTime,
                endTime,
                title,
                client.name,
                data.trainer.displayName,
            )
        }
    data = data.copy(workouts = (data.workouts + added).sortedWith(compareBy({ it.dateIso }, { it.startTime })))
    return buildJsonObject {
        putJsonArray("appointment_ids") { added.forEach { add(it.id) } }
        put("relationships_id", relationshipId)
        putJsonArray("dates") { days.forEach { add(it) } }
    }
}
