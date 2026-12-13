package ru.alexbur.fintess_manager.feature.calendar.domain.interactor

import kotlinx.coroutines.flow.combine
import kotlinx.datetime.LocalDate
import ru.alexbur.fintess_manager.common_presentation.local.ActiveRole
import ru.alexbur.fintess_manager.common_presentation.local.FitnessStore
import ru.alexbur.fintess_manager.core.utils.safeRunCatching
import ru.alexbur.fintess_manager.feature.calendar.domain.models.Appointment

internal class LocalSchedule(private val store: FitnessStore) : WeeklySchedule {
    val clients = store.clients

    override fun observeWeek(startDate: String, endDate: String) =
        combine(store.role, store.clients, store.trainers, store.workouts) { role, clients, trainers, workouts ->
            val ids = when (role) {
                ActiveRole.Trainer -> clients.map { it.relationshipId }.toSet()
                ActiveRole.Client -> trainers.map { it.relationshipId }.toSet()
                null -> emptySet()
            }
            val items = workouts.asSequence()
                .filter { it.relationshipId in ids && it.dateIso in startDate..endDate }
                .sortedBy { it.startTime }
                .map {
                    Appointment(
                        id = it.id,
                        dayNumber = LocalDate.parse(it.dateIso).dayOfMonth,
                        time = it.startTime,
                        duration = it.endTime,
                        title = it.title,
                        clientName = it.clientName,
                        trainerName = it.trainerName,
                        status = if (it.active) Appointment.Status.ACTIVE else Appointment.Status.SOON,
                    )
                }.toList()
            ScheduleWeek(role ?: ActiveRole.Client, items)
        }

    fun create(relationshipId: String, dates: List<LocalDate>, time: String, title: String) = safeRunCatching {
        require(store.role.value == ActiveRole.Trainer) { "Создавать тренировки может только тренер" }
        require(clients.value.any { it.relationshipId == relationshipId }) { "Выберите клиента" }
        store.createWorkouts(relationshipId, dates.map { it.toString() }, time, title)
    }
}
