package ru.alexbur.fintess_manager.feature.calendar.presentation

import androidx.compose.runtime.Immutable
import ru.alexbur.fintess_manager.common_presentation.mvi.ViewState
import ru.alexbur.fintess_manager.common_presentation.session.ActiveRole

@Immutable
internal data class CalendarViewState(
    val days: List<CalendarDay>,
    val selectedDayNumber: Int,
    val sectionTitle: String,
    val workouts: List<WorkoutItem>,
    val role: ActiveRole? = null,
    val isLoading: Boolean = false,
    val isError: Boolean = false,
) : ViewState

internal val weekDays = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")

@Immutable
internal data class CalendarDay(
    val name: String,
    val number: Int,
    val isToday: Boolean = false,
)

@Immutable
internal data class WorkoutItem(
    val time: String,
    val duration: String,
    val title: String,
    val participant: String,
    val status: WorkoutStatus,
)

internal enum class WorkoutStatus { Active, Soon }
