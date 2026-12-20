package ru.alexbur.fintess_manager.feature.calendar.data.repository

import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import ru.alexbur.fintess_manager.common_presentation.session.ActiveRole
import ru.alexbur.fintess_manager.core.DispatcherProvider
import ru.alexbur.fintess_manager.feature.calendar.data.api.CalendarApi
import ru.alexbur.fintess_manager.feature.calendar.data.mapper.CalendarMapper
import ru.alexbur.fintess_manager.feature.calendar.data.models.request.AppointmentsRequest
import ru.alexbur.fintess_manager.feature.calendar.domain.models.WorkoutDraft
import ru.alexbur.fintess_manager.feature.calendar.domain.repository.CalendarRepository

internal class CalendarRepositoryImpl(
    private val api: CalendarApi,
    private val mapper: CalendarMapper,
    private val dispatcherProvider: DispatcherProvider,
) : CalendarRepository {
    override suspend fun getAppointments(
        startDate: LocalDate,
        endDate: LocalDate,
        role: ActiveRole,
        timeZone: String,
    ) = withContext(dispatcherProvider.io()) {
        val request =
            AppointmentsRequest(
                role = role.name.lowercase(),
                startDate = startDate.toString(),
                endDate = endDate.toString(),
                timeZone = timeZone,
            )
        api
            .getAppointments(request)
            .appointments
            .map(mapper::map)
            .sortedBy { it.time }
    }

    override suspend fun clients(
        query: String,
        limit: Int,
        offset: Int,
    ) = withContext(dispatcherProvider.io()) {
        mapper.map(api.clients(query, limit, offset))
    }

    override suspend fun create(
        draft: WorkoutDraft,
        idempotencyKey: String,
    ) = withContext(dispatcherProvider.io()) {
        val result = mapper.map(api.create(mapper.map(draft), idempotencyKey))
        check(
            result.relationshipId == draft.relationshipId && result.dates.sorted() == draft.dates &&
                result.appointmentIds.distinct().size == draft.dates.size,
        )
        result
    }
}
