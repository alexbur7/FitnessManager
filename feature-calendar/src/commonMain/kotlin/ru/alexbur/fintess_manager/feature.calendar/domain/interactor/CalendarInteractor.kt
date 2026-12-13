package ru.alexbur.fintess_manager.feature.calendar.domain.interactor

import kotlinx.coroutines.flow.flow
import ru.alexbur.fintess_manager.common_presentation.local.ActiveRole
import ru.alexbur.fintess_manager.core.utils.safeRunCatching
import ru.alexbur.fintess_manager.feature.calendar.domain.repository.CalendarRepository

internal class CalendarInteractor(
    private val repository: CalendarRepository,
) : WeeklySchedule {
    override fun observeWeek(startDate: String, endDate: String) = flow {
        val appointments = safeRunCatching {
            repository.getAppointments(startDate = startDate, endDate = endDate)
        }.getOrThrow()
        emit(ScheduleWeek(ActiveRole.Trainer, appointments))
    }
}
