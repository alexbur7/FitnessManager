package ru.alexbur.fintess_manager.feature.calendar.domain.interactor

import kotlinx.coroutines.flow.Flow
import ru.alexbur.fintess_manager.common_presentation.local.ActiveRole
import ru.alexbur.fintess_manager.feature.calendar.domain.models.Appointment

internal data class ScheduleWeek(val role: ActiveRole, val appointments: List<Appointment>)

internal interface WeeklySchedule {
    fun observeWeek(startDate: String, endDate: String): Flow<ScheduleWeek>
}
