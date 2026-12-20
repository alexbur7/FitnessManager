package ru.alexbur.fintess_manager.feature.calendar.presentation

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.datetime.LocalDate
import ru.alexbur.fintess_manager.common_presentation.session.ActiveRole
import ru.alexbur.fintess_manager.common_presentation.session.RoleProvider
import ru.alexbur.fintess_manager.feature.calendar.domain.models.Appointment
import ru.alexbur.fintess_manager.feature.calendar.domain.models.ClientOptionsPage
import ru.alexbur.fintess_manager.feature.calendar.domain.models.CreatedWorkouts
import ru.alexbur.fintess_manager.feature.calendar.domain.models.WorkoutDraft
import ru.alexbur.fintess_manager.feature.calendar.domain.repository.CalendarRepository

internal class TestSession : RoleProvider {
    override val role = MutableStateFlow<ActiveRole?>(ActiveRole.Trainer)
    override val timeZone = "Europe/Moscow"
}

internal open class TestCalendarRepository : CalendarRepository {
    override suspend fun getAppointments(
        startDate: LocalDate,
        endDate: LocalDate,
        role: ActiveRole,
        timeZone: String,
    ): List<Appointment> = error("Unexpected week request")

    override suspend fun clients(
        query: String,
        limit: Int,
        offset: Int,
    ): ClientOptionsPage = error("Unexpected clients request")

    override suspend fun create(
        draft: WorkoutDraft,
        idempotencyKey: String,
    ): CreatedWorkouts = error("Unexpected create request")
}
