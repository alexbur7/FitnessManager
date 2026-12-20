package ru.alexbur.fintess_manager.feature.calendar.data.mapper

import kotlinx.datetime.LocalDate
import ru.alexbur.fintess_manager.feature.calendar.data.models.request.CreateWorkoutsRequest
import ru.alexbur.fintess_manager.feature.calendar.data.models.response.AppointmentResponse
import ru.alexbur.fintess_manager.feature.calendar.data.models.response.ClientOptionsResponse
import ru.alexbur.fintess_manager.feature.calendar.data.models.response.CreatedWorkoutsResponse
import ru.alexbur.fintess_manager.feature.calendar.domain.models.Appointment
import ru.alexbur.fintess_manager.feature.calendar.domain.models.ClientOption
import ru.alexbur.fintess_manager.feature.calendar.domain.models.ClientOptionsPage
import ru.alexbur.fintess_manager.feature.calendar.domain.models.CreatedWorkouts
import ru.alexbur.fintess_manager.feature.calendar.domain.models.WorkoutDraft

internal class CalendarMapper {
    fun map(response: AppointmentResponse) =
        Appointment(
            id = response.id,
            relationshipId = response.relationshipId,
            date = LocalDate.parse(response.date),
            time = response.time,
            endTime = response.endTime,
            title = response.title,
            clientName = response.clientName,
            trainerName = response.trainerName,
            status = Appointment.Status.create(response.status),
        )

    fun map(response: ClientOptionsResponse) =
        ClientOptionsPage(
            clients =
                response.clients.map {
                    ClientOption(it.relationshipId, "${it.firstName} ${it.lastName}".trim(), it.remainingWorkouts)
                },
            total = response.total,
        )

    fun map(draft: WorkoutDraft) =
        CreateWorkoutsRequest(
            relationshipId = draft.relationshipId,
            dates = draft.dates.map { it.toString() },
            startTime = draft.startTime,
            durationMinutes = draft.durationMinutes,
            timeZone = draft.timeZone,
            title = draft.title,
        )

    fun map(response: CreatedWorkoutsResponse) =
        CreatedWorkouts(
            appointmentIds = response.appointmentIds,
            relationshipId = response.relationshipId,
            dates = response.dates.map { LocalDate.parse(it) },
        )
}
