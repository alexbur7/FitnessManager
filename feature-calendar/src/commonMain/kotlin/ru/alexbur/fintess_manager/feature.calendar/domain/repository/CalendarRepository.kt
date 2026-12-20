package ru.alexbur.fintess_manager.feature.calendar.domain.repository

import kotlinx.datetime.LocalDate
import ru.alexbur.fintess_manager.common_presentation.session.ActiveRole
import ru.alexbur.fintess_manager.feature.calendar.domain.models.Appointment
import ru.alexbur.fintess_manager.feature.calendar.domain.models.ClientOptionsPage
import ru.alexbur.fintess_manager.feature.calendar.domain.models.CreatedWorkouts
import ru.alexbur.fintess_manager.feature.calendar.domain.models.WorkoutDraft

internal interface CalendarRepository {
    suspend fun getAppointments(
        startDate: LocalDate,
        endDate: LocalDate,
        role: ActiveRole,
        timeZone: String,
    ): List<Appointment>

    suspend fun clients(
        query: String,
        limit: Int,
        offset: Int,
    ): ClientOptionsPage

    suspend fun create(
        draft: WorkoutDraft,
        idempotencyKey: String,
    ): CreatedWorkouts
}
