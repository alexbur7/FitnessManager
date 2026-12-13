package ru.alexbur.fintess_manager.feature.calendar.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import ru.alexbur.fintess_manager.common_presentation.EventFlow
import ru.alexbur.fintess_manager.common_presentation.MutableEventFlow
import ru.alexbur.fintess_manager.common_presentation.error_handler.FitnessManagerErrorHandler
import ru.alexbur.fintess_manager.common_presentation.local.ActiveRole
import ru.alexbur.fintess_manager.common_presentation.mvi.Navigation
import ru.alexbur.fintess_manager.feature.calendar.domain.interactor.WeeklySchedule
import ru.alexbur.fintess_manager.feature.calendar.domain.models.Appointment

internal class CalendarViewModel(
    private val interactor: WeeklySchedule,
    private val errorHandler: FitnessManagerErrorHandler,
    selection: CalendarSelection = CalendarSelection(),
) : ViewModel() {

    private val today = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
    private var monday = today.minus(today.dayOfWeek.ordinal, DateTimeUnit.DAY)

    private fun buildWeekDays(weekMonday: LocalDate): List<CalendarDay> = (0..6).map { i ->
        val date = weekMonday.plus(i, DateTimeUnit.DAY)
        CalendarDay(
            name = weekDays[i],
            number = date.dayOfMonth,
            isToday = date == today,
        )
    }

    private val _viewState = MutableStateFlow(
        CalendarViewState(
            days = buildWeekDays(monday),
            selectedDayNumber = today.dayOfMonth,
            sectionTitle = "",
            workouts = emptyList(),
            isLoading = true,
        ),
    )
    val viewState: StateFlow<CalendarViewState> = _viewState.asStateFlow()

    private val _viewEvent = MutableEventFlow()
    val viewEvent: EventFlow = _viewEvent

    private var allAppointments: List<Appointment>? = null
    private var appointmentsJob: Job? = null

    init {
        loadAppointments()
        viewModelScope.launch {
            selection.dates.collect { date ->
                showWeek(date.minus(date.dayOfWeek.ordinal, DateTimeUnit.DAY), date.dayOfMonth)
            }
        }
    }

    fun obtainAction(action: CalendarAction) {
        when (action) {
            is CalendarAction.DaySelected -> selectDay(action.dayNumber)
            CalendarAction.NextWeek -> shiftWeek(offset = 1)
            CalendarAction.PreviousWeek -> shiftWeek(offset = -1)
            CalendarAction.CreateWorkout -> {
                val state = _viewState.value
                if (state.role != ActiveRole.Trainer) return
                val index = state.days.indexOfFirst { it.number == state.selectedDayNumber }
                if (index >= 0) {
                    val date = monday.plus(index, DateTimeUnit.DAY)
                    _viewEvent.trySend(Navigation(CreateWorkoutRoute(date.toString())))
                }
            }
            CalendarAction.Retry -> {
                _viewState.value = _viewState.value.copy(isLoading = true, isError = false)
                loadAppointments()
            }
        }
    }

    private fun shiftWeek(offset: Int) {
        showWeek(monday.plus(offset * 7, DateTimeUnit.DAY))
    }

    private fun showWeek(start: LocalDate, selected: Int? = null) {
        monday = start
        val newDays = buildWeekDays(monday)
        val newSelectedDay = selected ?: newDays.firstOrNull { it.isToday }?.number ?: newDays.first().number
        allAppointments = null
        _viewState.value = _viewState.value.copy(
            days = newDays,
            selectedDayNumber = newSelectedDay,
            workouts = emptyList(),
            sectionTitle = "",
            isLoading = true,
            isError = false,
        )
        loadAppointments()
    }

    private fun loadAppointments() {
        appointmentsJob?.cancel()
        val start = monday.toString()
        val end = monday.plus(6, DateTimeUnit.DAY).toString()
        appointmentsJob = viewModelScope.launch {
            interactor.observeWeek(start, end)
                .catch { error ->
                    ensureActive()
                    _viewState.value = _viewState.value.copy(isLoading = false, isError = true)
                    _viewEvent.send(errorHandler.handleError(error))
                }
                .collect { week ->
                    ensureActive()
                    allAppointments = week.appointments
                    updateStateForDay(_viewState.value.selectedDayNumber, week.role)
                }
        }
    }

    private fun selectDay(dayNumber: Int) {
        if (allAppointments != null) {
            updateStateForDay(dayNumber)
        } else {
            _viewState.value = _viewState.value.copy(selectedDayNumber = dayNumber)
        }
    }

    private fun updateStateForDay(dayNumber: Int, role: ActiveRole? = _viewState.value.role) {
        val filtered = allAppointments.orEmpty().filter { it.dayNumber == dayNumber }
        val day = _viewState.value.days.find { it.number == dayNumber }
        _viewState.value = _viewState.value.copy(
            selectedDayNumber = dayNumber,
            role = role,
            workouts = filtered.map { it.toWorkoutItem(role) },
            sectionTitle = buildSectionTitle(
                count = filtered.size,
                isToday = day?.isToday ?: false,
                dayName = day?.name.orEmpty(),
            ),
            isLoading = false,
        )
    }

    private fun buildSectionTitle(count: Int, isToday: Boolean, dayName: String): String {
        val prefix = if (isToday) "Сегодня" else dayName
        val word = when {
            count % 100 in 11..14 -> "тренировок"
            count % 10 == 1 -> "тренировка"
            count % 10 in 2..4 -> "тренировки"
            else -> "тренировок"
        }
        return "$prefix — $count $word"
    }

    private fun Appointment.toWorkoutItem(role: ActiveRole?) = WorkoutItem(
        time = time,
        duration = duration,
        title = title,
        participant = if (role == ActiveRole.Client) trainerName.orEmpty() else clientName,
        status = when (status) {
            Appointment.Status.ACTIVE -> WorkoutStatus.Active
            Appointment.Status.SOON -> WorkoutStatus.Soon
        },
    )
}
