package ru.alexbur.fintess_manager.feature.calendar.presentation.create

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import ru.alexbur.fintess_manager.common_presentation.EventFlow
import ru.alexbur.fintess_manager.common_presentation.MutableEventFlow
import ru.alexbur.fintess_manager.common_presentation.local.ClientOption
import ru.alexbur.fintess_manager.common_presentation.mvi.PopBackStack
import ru.alexbur.fintess_manager.feature.calendar.domain.interactor.LocalSchedule
import ru.alexbur.fintess_manager.feature.calendar.presentation.CalendarSelection

internal fun LocalDate.week(): List<LocalDate> {
    val monday = minus(dayOfWeek.ordinal, DateTimeUnit.DAY)
    return List(7) { monday.plus(it, DateTimeUnit.DAY) }
}

internal data class CreateWorkoutState(
    val date: LocalDate,
    val clients: List<ClientOption>,
    val selectedId: String? = null,
    val title: String = "",
    val time: String = "",
    val dates: Set<LocalDate> = setOf(date),
    val error: String? = null,
    val submitted: Boolean = false,
) {
    val client: ClientOption? get() = clients.firstOrNull { it.relationshipId == selectedId }
}

internal sealed interface CreateAction {
    data class PickClient(val id: String) : CreateAction
    data class Title(val value: String) : CreateAction
    data class Time(val value: String) : CreateAction
    data class Date(val date: LocalDate) : CreateAction
    data class ToggleDay(val date: LocalDate) : CreateAction
    data object Save : CreateAction
}

internal class CreateWorkoutViewModel(
    dateIso: String,
    private val schedule: LocalSchedule,
    private val selection: CalendarSelection,
) : ViewModel() {
    private val _viewState = MutableStateFlow(
        CreateWorkoutState(LocalDate.parse(dateIso), schedule.clients.value),
    )
    val viewState = _viewState.asStateFlow()
    private val events = MutableEventFlow()
    val viewEvent: EventFlow = events

    init {
        viewModelScope.launch {
            schedule.clients.collect { clients -> _viewState.update { it.copy(clients = clients) } }
        }
    }

    fun obtainAction(action: CreateAction) {
        val state = _viewState.value.copy(error = null)
        if (state.submitted) return
        _viewState.value = when (action) {
            is CreateAction.PickClient -> state.copy(selectedId = action.id)
            is CreateAction.Title -> state.copy(title = action.value)
            is CreateAction.Time -> state.copy(time = action.value.filter { it in '0'..'9' }.take(4))
            is CreateAction.Date -> state.copy(date = action.date, dates = setOf(action.date))
            is CreateAction.ToggleDay -> {
                if (action.date !in state.date.week()) return
                val dates = if (action.date in state.dates) state.dates - action.date else state.dates + action.date
                if (dates.isEmpty()) return
                state.copy(dates = dates, date = state.date.takeIf { it in dates } ?: dates.min())
            }
            CreateAction.Save -> save(state)
        }
    }

    private fun save(state: CreateWorkoutState): CreateWorkoutState {
        val client = state.client ?: return state.copy(error = "Выберите клиента")
        if (state.title.isBlank()) return state.copy(error = "Укажите название тренировки")
        val digits = state.time
        if (digits.length != 4 || digits.take(2).toInt() > 23 || digits.takeLast(2).toInt() > 59) {
            return state.copy(error = "Введите время от 00:00 до 23:59")
        }
        if (digits.startsWith("23")) {
            return state.copy(error = "Тренировка длится час. Выберите начало до 23:00")
        }
        val time = digits.take(2) + ":" + digits.takeLast(2)
        return schedule.create(client.relationshipId, state.dates.sorted(), time, state.title.trim()).fold(
            onSuccess = {
                selection.show(state.date)
                events.trySend(PopBackStack())
                state.copy(submitted = true)
            },
            onFailure = {
                val message = (it as? IllegalArgumentException)?.message ?: "Не удалось создать тренировку"
                state.copy(error = message)
            },
        )
    }
}
