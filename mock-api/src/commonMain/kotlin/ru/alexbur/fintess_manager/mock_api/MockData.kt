package ru.alexbur.fintess_manager.mock_api

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

internal enum class ActiveRole { Trainer, Client }

@Serializable
internal data class ClientOption(
    val relationshipId: String,
    val name: String,
    val remainingWorkouts: Int,
    val sinceIso: String? = null,
    val birthdayIso: String? = null,
)

@Serializable
internal data class TrainerOption(
    val relationshipId: String,
    val name: String,
    val remainingWorkouts: Int,
    val totalWorkouts: Int,
    val sinceIso: String,
)

@Serializable
internal data class LocalWorkout(
    val id: Long,
    val relationshipId: String,
    val dateIso: String,
    val startTime: String,
    val endTime: String,
    val title: String,
    val clientName: String,
    val trainerName: String,
    val active: Boolean = false,
)

@Serializable
internal data class Invitation(
    val code: String,
    val expiresIso: String,
)

@Serializable
internal data class Receipt(
    val request: JsonObject,
    val response: JsonObject,
    val expiresAt: Long,
)

@Serializable
internal data class Measurement(
    val date: LocalDate,
    val tenths: Int,
)

@Serializable
internal data class Progress(
    val goalTenths: Int?,
    val workouts: Int,
    val history: List<Measurement>,
)

internal fun initialProgress(date: LocalDate) =
    Progress(
        750,
        47,
        listOf(
            Measurement(date.minus(6, DateTimeUnit.DAY), 836),
            Measurement(date.minus(3, DateTimeUnit.DAY), 830),
            Measurement(date, 824),
        ),
    )

@Serializable
internal data class LocalProfile(
    val fullName: String,
    val birthday: LocalDate? = LocalDate(1990, 3, 15),
    val notifications: Boolean = true,
) {
    val displayName: String get() =
        fullName
            .split(" ")
            .take(2)
            .reversed()
            .joinToString(" ")
}

@Serializable
internal data class Snapshot(
    val trainer: LocalProfile = LocalProfile("Петров Иван Сергеевич"),
    val client: LocalProfile = LocalProfile("Морозов Андрей Игоревич"),
    val role: ActiveRole? = null,
    val clients: List<ClientOption>,
    val trainers: List<TrainerOption>,
    val workouts: List<LocalWorkout>,
    val invitation: Invitation,
    val progress: Progress? = null,
    val receipts: Map<String, Receipt> = emptyMap(),
    val email: String? = null,
    val accessToken: String? = null,
    val refreshToken: String? = null,
)

private const val DEMO_TRAINER = "Иван Петров"
internal const val SHARED_ID = "demo-linked"

internal fun invitationFor(
    code: String,
    date: LocalDate,
) = Invitation(code, date.plus(6, DateTimeUnit.DAY).toString())

internal fun initialData(date: LocalDate): Snapshot {
    val clients =
        listOf(
            ClientOption("c1", "Алексей Смирнов", 12),
            ClientOption("c2", "Мария Козлова", 5),
            ClientOption("c3", "Дмитрий Волков", 2),
            ClientOption("c4", "Наталья Иванова", 20),
        )
    val trainers =
        listOf(
            TrainerOption("t1", "Алексей Смирнов", 12, 142, "2024-03-01"),
            TrainerOption("t2", "Анна Новикова", 8, 214, "2024-04-23"),
            TrainerOption("t3", "Михаил Соколов", 5, 89, "2025-03-01"),
            TrainerOption("t4", "Ольга Лебедева", 7, 177, "2025-02-01"),
        )
    val day = date.toString()
    val workouts =
        listOf(
            LocalWorkout(1, "c1", day, "08:00", "09:00", "Силовая", clients[0].name, DEMO_TRAINER, true),
            LocalWorkout(2, "c2", day, "11:30", "12:30", "Кардио", clients[1].name, DEMO_TRAINER),
            LocalWorkout(3, "t1", day, "11:30", "12:30", "Кардио + растяжка", "Андрей Морозов", trainers[0].name),
            LocalWorkout(4, "t3", day, "16:00", "17:00", "Силовая тренировка", "Андрей Морозов", trainers[2].name),
        )
    return Snapshot(
        clients = clients,
        trainers = trainers,
        workouts = workouts,
        invitation = invitationFor("IP-7X4K", date),
    )
}
