package ru.alexbur.fintess_manager.feature.calendar.presentation.create

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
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
import ru.alexbur.fintess_manager.common_presentation.error_handler.FitnessManagerErrorHandler
import ru.alexbur.fintess_manager.common_presentation.mvi.PopBackStack
import ru.alexbur.fintess_manager.common_presentation.mvi.ShowSnackBar
import ru.alexbur.fintess_manager.feature.calendar.domain.interactor.CalendarInteractor
import ru.alexbur.fintess_manager.feature.calendar.domain.models.ClientOption
import ru.alexbur.fintess_manager.feature.calendar.domain.models.WorkoutDraft
import ru.alexbur.fintess_manager.feature.calendar.presentation.CalendarSelection
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

internal fun LocalDate.week(): List<LocalDate> {
    val monday = minus(dayOfWeek.ordinal, DateTimeUnit.DAY)
    return List(7) { monday.plus(it, DateTimeUnit.DAY) }
}

internal data class ClientPickerState(
    val query: String = "",
    val clients: List<ClientOption> = emptyList(),
    val loading: Boolean = false,
    val hasMore: Boolean = false,
    val error: String? = null,
)

internal data class CreateWorkoutState(
    val date: LocalDate,
    val picker: ClientPickerState? = null,
    val client: ClientOption? = null,
    val title: String = "",
    val time: String = "",
    val dates: Set<LocalDate> = setOf(date),
    val error: String? = null,
    val submitting: Boolean = false,
    val submitted: Boolean = false,
) {
    val busy: Boolean get() = submitting || submitted
}

internal sealed interface CreateAction {
    data object OpenPicker : CreateAction

    data object ClosePicker : CreateAction

    data class Search(
        val query: String,
    ) : CreateAction

    data object LoadPage : CreateAction

    data class PickClient(
        val id: String,
    ) : CreateAction

    data class Title(
        val value: String,
    ) : CreateAction

    data class Time(
        val value: String,
    ) : CreateAction

    data class Date(
        val date: LocalDate,
    ) : CreateAction

    data class ToggleDay(
        val date: LocalDate,
    ) : CreateAction

    data object Save : CreateAction
}

internal class CreateWorkoutViewModel(
    dateIso: String,
    private val interactor: CalendarInteractor,
    private val selection: CalendarSelection,
    private val errorHandler: FitnessManagerErrorHandler,
) : ViewModel() {
    private val _viewState = MutableStateFlow(CreateWorkoutState(LocalDate.parse(dateIso)))
    val viewState = _viewState.asStateFlow()
    private val events = MutableEventFlow()
    val viewEvent: EventFlow = events
    private var searchJob: Job? = null
    private var lastSubmission: Pair<WorkoutDraft, String>? = null

    fun obtainAction(action: CreateAction) {
        val state = _viewState.value.copy(error = null)
        if (state.busy) return
        _viewState.value =
            when (action) {
                CreateAction.OpenPicker -> {
                    return loadPage(ClientPickerState())
                }

                is CreateAction.Search -> {
                    return loadPage(ClientPickerState(query = action.query), debounce = true)
                }

                CreateAction.LoadPage -> {
                    val picker = state.picker ?: return
                    if (!picker.loading && (picker.hasMore || picker.error != null)) loadPage(picker)
                    return
                }

                CreateAction.ClosePicker -> {
                    searchJob?.cancel()
                    state.copy(picker = null)
                }

                is CreateAction.PickClient -> {
                    val client = state.picker?.clients?.find { it.relationshipId == action.id } ?: return
                    searchJob?.cancel()
                    state.copy(client = client, picker = null)
                }

                is CreateAction.Title -> {
                    state.copy(title = action.value)
                }

                is CreateAction.Time -> {
                    state.copy(time = action.value.filter { it in '0'..'9' }.take(4))
                }

                is CreateAction.Date -> {
                    state.copy(date = action.date, dates = setOf(action.date))
                }

                is CreateAction.ToggleDay -> {
                    if (action.date !in state.date.week()) return
                    val dates = if (action.date in state.dates) state.dates - action.date else state.dates + action.date
                    if (dates.isEmpty()) return
                    state.copy(dates = dates, date = state.date.takeIf { it in dates } ?: dates.min())
                }

                CreateAction.Save -> {
                    return save(state)
                }
            }
    }

    private fun loadPage(
        picker: ClientPickerState,
        debounce: Boolean = false,
    ) {
        searchJob?.cancel()
        _viewState.update { it.copy(picker = picker.copy(loading = true, error = null)) }
        searchJob =
            viewModelScope.launch {
                if (debounce) delay(250)
                val result = interactor.clients(picker.query, picker.clients.size)
                ensureActive()
                val next =
                    result.fold(
                        onSuccess = { page ->
                            val all = picker.clients + page.clients
                            picker.copy(
                                clients = all,
                                hasMore = page.clients.isNotEmpty() && all.size < page.total,
                                error = null,
                            )
                        },
                        onFailure = { picker.copy(error = message(it, "Не удалось загрузить клиентов")) },
                    )
                _viewState.update { it.copy(picker = next) }
            }
    }

    @OptIn(ExperimentalUuidApi::class)
    private fun save(state: CreateWorkoutState) {
        val client = state.client
        val digits = state.time
        val error =
            when {
                client == null -> {
                    "Выберите клиента"
                }

                state.title.isBlank() -> {
                    "Укажите название тренировки"
                }

                digits.length != 4 || digits.take(2).toInt() > 23 || digits.takeLast(2).toInt() > 59 -> {
                    "Введите время от 00:00 до 23:59"
                }

                digits.startsWith("23") -> {
                    "Тренировка длится час. Выберите начало до 23:00"
                }

                else -> {
                    null
                }
            }
        if (error != null || client == null) {
            _viewState.value = state.copy(error = error)
            return
        }
        val draft =
            WorkoutDraft(
                relationshipId = client.relationshipId,
                dates = state.dates.sorted(),
                startTime = digits.take(2) + ":" + digits.takeLast(2),
                title = state.title.trim(),
                timeZone = interactor.timeZone,
            )
        // Повтор после обрыва связи должен вернуть уже созданные занятия.
        val key = lastSubmission?.takeIf { it.first == draft }?.second ?: Uuid.random().toString()
        lastSubmission = draft to key
        _viewState.value = state.copy(submitting = true)
        viewModelScope.launch {
            val result = interactor.create(draft, key)
            ensureActive()
            result
                .onSuccess {
                    _viewState.value = state.copy(submitted = true)
                    selection.show(state.date)
                    events.send(PopBackStack())
                }.onFailure {
                    _viewState.value = state.copy(error = message(it, "Не удалось создать тренировку"))
                }
        }
    }

    private fun message(
        error: Throwable,
        fallback: String,
    ): String = (errorHandler.handleError(error) as? ShowSnackBar)?.settings?.message ?: fallback
}
