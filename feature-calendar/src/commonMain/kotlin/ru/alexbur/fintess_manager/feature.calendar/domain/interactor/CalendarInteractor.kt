package ru.alexbur.fintess_manager.feature.calendar.domain.interactor

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import ru.alexbur.fintess_manager.common_presentation.session.ActiveRole
import ru.alexbur.fintess_manager.common_presentation.session.RoleProvider
import ru.alexbur.fintess_manager.core.utils.safeRunCatching
import ru.alexbur.fintess_manager.feature.calendar.domain.models.WorkoutDraft
import ru.alexbur.fintess_manager.feature.calendar.domain.repository.CalendarRepository

internal class CalendarInteractor(
    private val repository: CalendarRepository,
    private val session: RoleProvider,
) {
    val role get() = session.role
    val timeZone get() = session.timeZone

    suspend fun week(
        monday: LocalDate,
        role: ActiveRole,
    ) = safeRunCatching {
        repository.getAppointments(monday, monday.plus(6, DateTimeUnit.DAY), role, session.timeZone)
    }

    suspend fun clients(
        query: String,
        offset: Int,
    ) = safeRunCatching {
        repository.clients(query.trim(), limit = 20, offset = offset)
    }

    suspend fun create(
        draft: WorkoutDraft,
        idempotencyKey: String,
    ) = safeRunCatching {
        require(role.value == ActiveRole.Trainer) { "Создавать тренировки может только тренер" }
        repository.create(draft, idempotencyKey)
    }
}
