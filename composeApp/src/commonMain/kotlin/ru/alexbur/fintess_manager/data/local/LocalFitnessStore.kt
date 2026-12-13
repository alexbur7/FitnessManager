package ru.alexbur.fintess_manager.data.local

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.datetime.Clock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import ru.alexbur.fintess_manager.common_presentation.local.ActiveRole
import ru.alexbur.fintess_manager.common_presentation.local.ClientOption
import ru.alexbur.fintess_manager.common_presentation.local.FitnessStore
import ru.alexbur.fintess_manager.common_presentation.local.Invitation
import ru.alexbur.fintess_manager.common_presentation.local.LocalWorkout
import ru.alexbur.fintess_manager.common_presentation.local.TrainerOption
import kotlin.random.Random

internal fun today() = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date

@Serializable
internal data class LocalProfile(
    val fullName: String,
    val birthday: LocalDate = LocalDate(1990, 3, 15),
    val notifications: Boolean = true,
) {
    val displayName: String get() = fullName.split(" ").let { "${it[1]} ${it[0]}" }
}

@Serializable
private data class Snapshot(
    val trainer: LocalProfile = LocalProfile("Петров Иван Сергеевич"),
    val client: LocalProfile = LocalProfile("Морозов Андрей Игоревич"),
    val role: ActiveRole? = null,
    val clients: List<ClientOption>,
    val trainers: List<TrainerOption>,
    val workouts: List<LocalWorkout>,
    val invitation: Invitation,
)

// One local device simulates two participants until the server owns their relationship.
// Commands run on the UI thread and commit the complete snapshot before publishing changes.
internal class LocalFitnessStore(
    saved: String?,
    private val persist: (String) -> Unit,
    private val date: () -> LocalDate = ::today,
) : FitnessStore {
    private var data = saved?.let { runCatching { Json.decodeFromString<Snapshot>(it) }.getOrNull() }
        ?: initialData(date()).also { persist(Json.encodeToString(it)) }
    private val currentRole = MutableStateFlow(data.role)
    private val clientList = MutableStateFlow(data.clients)
    private val trainerList = MutableStateFlow(data.trainers)
    private val schedule = MutableStateFlow(data.workouts)
    private val currentInvitation = MutableStateFlow(data.invitation)

    override val role = currentRole.asStateFlow()
    override val clients = clientList.asStateFlow()
    override val trainers = trainerList.asStateFlow()
    override val workouts = schedule.asStateFlow()
    override val invitation = currentInvitation.asStateFlow()

    private fun commit(next: Snapshot) {
        persist(Json.encodeToString(next))
        data = next
        currentRole.value = next.role
        clientList.value = next.clients
        trainerList.value = next.trainers
        schedule.value = next.workouts
        currentInvitation.value = next.invitation
    }

    override fun selectRole(role: ActiveRole) = commit(data.copy(role = role))

    fun profile(role: ActiveRole) = if (role == ActiveRole.Trainer) data.trainer else data.client

    fun updateProfile(role: ActiveRole, profile: LocalProfile) {
        val updated = if (role == ActiveRole.Trainer) data.copy(trainer = profile) else data.copy(client = profile)
        commit(updated.copy(
            clients = data.clients.map {
                if (it.relationshipId == SHARED_ID) it.copy(
                    name = updated.client.displayName,
                    birthdayIso = updated.client.birthday.toString(),
                ) else it
            },
            trainers = data.trainers.map {
                if (it.relationshipId == SHARED_ID) it.copy(name = updated.trainer.displayName) else it
            },
            workouts = data.workouts.map {
                if (it.relationshipId == SHARED_ID) it.copy(
                    clientName = updated.client.displayName,
                    trainerName = updated.trainer.displayName,
                ) else it
            },
        ))
    }

    override fun createWorkouts(
        relationshipId: String,
        datesIso: List<String>,
        startTime: String,
        title: String,
    ) {
        require(data.role == ActiveRole.Trainer) { "Создавать занятия может только тренер" }
        val client = data.clients.find { it.relationshipId == relationshipId }
        requireNotNull(client) { "Выберите клиента" }
        require(title.isNotBlank()) { "Введите название тренировки" }
        require(datesIso.isNotEmpty()) { "Выберите день" }
        val dates = datesIso.map { LocalDate.parse(it).toString() }.distinct().sorted()
        val start = LocalTime.parse(startTime)
        require(start.hour < 23 && startTime.length == 5) { "Занятие должно закончиться в тот же день" }
        val endTime = LocalTime(start.hour + 1, start.minute).toString().take(5)
        val involved = data.clients.map { it.relationshipId }.toMutableSet()
        if (relationshipId == SHARED_ID) involved.addAll(data.trainers.map { it.relationshipId })
        val conflict = data.workouts.firstOrNull { event ->
            event.dateIso in dates && event.startTime < endTime && event.endTime > startTime &&
                event.relationshipId in involved
        }
        require(conflict == null) { "Время занято: ${conflict?.dateIso}, ${conflict?.startTime}" }
        val lastId = data.workouts.maxOfOrNull { it.id } ?: 0L
        val added = dates.mapIndexed { index, day ->
            LocalWorkout(lastId + index + 1, relationshipId, day, startTime, endTime, title.trim(),
                client.name, data.trainer.displayName)
        }
        commit(data.copy(workouts = (data.workouts + added).sortedWith(compareBy({ it.dateIso }, { it.startTime }))))
    }

    override fun renewInvitation() {
        val code = generateSequence {
            "IP-" + List(4) { "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".random(Random.Default) }.joinToString("")
        }.first { it != data.invitation.code }
        commit(data.copy(invitation = invitationFor(code, date())))
    }

    override fun findTrainer(code: String): String {
        require(code.trim().uppercase() == data.invitation.code) { "Неверный код приглашения" }
        require(date() <= LocalDate.parse(data.invitation.expiresIso)) { "Срок действия кода истёк" }
        require(data.trainers.none { it.relationshipId == SHARED_ID }) { "Тренер уже добавлен" }
        return data.trainer.displayName
    }

    override fun connect(code: String) {
        val trainer = findTrainer(code)
        commit(data.copy(
            trainers = data.trainers + TrainerOption(SHARED_ID, trainer, 5, 0, date().toString()),
            clients = data.clients + ClientOption(SHARED_ID, data.client.displayName, 5, date().toString(), data.client.birthday.toString()),
        ))
    }

    private companion object {
        const val DEMO_TRAINER = "Иван Петров"
        const val SHARED_ID = "demo-linked"

        fun invitationFor(code: String, date: LocalDate) =
            Invitation(code, date.plus(6, DateTimeUnit.DAY).toString())

        fun initialData(date: LocalDate): Snapshot {
            val clients = listOf(
                ClientOption("c1", "Алексей Смирнов", 12),
                ClientOption("c2", "Мария Козлова", 5),
                ClientOption("c3", "Дмитрий Волков", 2),
                ClientOption("c4", "Наталья Иванова", 20),
            )
            val trainers = listOf(
                TrainerOption("t1", "Алексей Смирнов", 12, 142, "2024-03-01"),
                TrainerOption("t2", "Анна Новикова", 8, 214, "2024-04-23"),
                TrainerOption("t3", "Михаил Соколов", 5, 89, "2025-03-01"),
                TrainerOption("t4", "Ольга Лебедева", 7, 177, "2025-02-01"),
            )
            val day = date.toString()
            val workouts = listOf(
                LocalWorkout(1, "c1", day, "08:00", "09:00", "Силовая", clients[0].name, DEMO_TRAINER, true),
                LocalWorkout(2, "c2", day, "11:30", "12:30", "Кардио", clients[1].name, DEMO_TRAINER),
                LocalWorkout(3, "t1", day, "11:30", "12:30", "Кардио + растяжка", "Андрей Морозов", trainers[0].name),
                LocalWorkout(4, "t3", day, "16:00", "17:00", "Силовая тренировка", "Андрей Морозов", trainers[2].name),
            )
            return Snapshot(
                clients = clients, trainers = trainers, workouts = workouts,
                invitation = invitationFor("IP-7X4K", date),
            )
        }
    }
}
