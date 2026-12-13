package ru.alexbur.fintess_manager.feature.clients.data.repository

import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.periodUntil
import kotlinx.datetime.todayIn
import ru.alexbur.fintess_manager.common_presentation.local.CurrentWeight
import ru.alexbur.fintess_manager.common_presentation.local.FitnessStore
import ru.alexbur.fintess_manager.feature.clients.domain.models.Client
import ru.alexbur.fintess_manager.feature.clients.domain.models.ClientDetail
import ru.alexbur.fintess_manager.feature.clients.domain.models.ClientTraining
import ru.alexbur.fintess_manager.feature.clients.domain.models.ClientTrainingStatus
import ru.alexbur.fintess_manager.feature.clients.domain.models.ClientsPage
import ru.alexbur.fintess_manager.feature.clients.domain.models.RelationshipDetail
import ru.alexbur.fintess_manager.feature.clients.domain.models.TrainerDetail
import ru.alexbur.fintess_manager.feature.clients.domain.repository.ClientTrainingsRepository
import ru.alexbur.fintess_manager.feature.clients.domain.repository.ClientsRepository

internal class LocalClientsRepository(private val store: FitnessStore) : ClientsRepository {
    override val changes = store.clients.drop(1).map { Unit }

    override suspend fun getClients(limit: Int, offset: Int, query: String): ClientsPage {
        val matches = store.clients.value.filter { it.name.contains(query.trim(), ignoreCase = true) }
        val clients = matches.drop(offset).take(limit).map {
            val status = when {
                it.remainingWorkouts <= 5 -> "Мало"
                it.remainingWorkouts >= 20 -> "Новый"
                else -> null
            }
            Client(it.relationshipId, it.name, it.remainingWorkouts, status)
        }
        return ClientsPage(clients, total = matches.size)
    }
}

internal class LocalTrainingsRepository(
    private val store: FitnessStore,
    private val trainerProfile: Boolean,
    private val currentWeight: CurrentWeight? = null,
) : ClientTrainingsRepository {
    override fun observeChanges(relationshipId: String) = store.workouts
        .map { rows -> rows.filter { it.relationshipId == relationshipId } }
        .distinctUntilChanged()
        .drop(1)
        .map { Unit }

    override suspend fun getClientDetail(relationshipId: String): RelationshipDetail {
        if (trainerProfile) {
            val trainer = store.trainers.value.firstOrNull { it.relationshipId == relationshipId }
                ?: error("Тренер не найден")
            return TrainerDetail(
                trainer.name, trainer.remainingWorkouts,
                "Пора продлить!".takeIf { trainer.remainingWorkouts <= 5 },
                LocalDate.parse(trainer.sinceIso), trainer.totalWorkouts,
            )
        }
        val client = store.clients.value.firstOrNull { it.relationshipId == relationshipId }
            ?: error("Клиент не найден")
        val birthday = client.birthdayIso?.let { LocalDate.parse(it) }
        val age = birthday?.periodUntil(Clock.System.todayIn(TimeZone.currentSystemDefault()))?.years
        val weight = if (client.sinceIso != null) currentWeight?.kilograms() else null
        return ClientDetail(
            relationshipId, client.name, client.remainingWorkouts,
            "Пора предложить продление!".takeIf { client.remainingWorkouts <= 5 },
            weightKg = weight ?: 68.4, heightCm = 168, age = age ?: 29,
            clientSince = client.sinceIso?.let { LocalDate.parse(it) } ?: LocalDate(2026, 3, 1),
        )
    }

    override suspend fun getClientTrainings(relationshipId: String, date: String) =
        store.workouts.value.filter { it.relationshipId == relationshipId && it.dateIso == date }
            .sortedBy { it.startTime }
            .map {
                ClientTraining(
                    id = it.id, startTime = it.startTime, endTime = it.endTime,
                    durationMinutes = 60, title = it.title,
                    status = if (it.active) ClientTrainingStatus.ACTIVE else ClientTrainingStatus.SOON,
                )
            }
}
