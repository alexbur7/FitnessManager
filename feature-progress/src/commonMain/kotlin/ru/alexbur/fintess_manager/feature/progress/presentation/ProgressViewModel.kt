package ru.alexbur.fintess_manager.feature.progress.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import ru.alexbur.fintess_manager.common_presentation.EventFlow
import ru.alexbur.fintess_manager.common_presentation.MutableEventFlow
import ru.alexbur.fintess_manager.common_presentation.error_handler.FitnessManagerErrorHandler
import ru.alexbur.fintess_manager.common_presentation.mvi.Navigation
import ru.alexbur.fintess_manager.common_presentation.mvi.ShowSnackBar
import ru.alexbur.fintess_manager.feature.progress.domain.Progress
import ru.alexbur.fintess_manager.feature.progress.domain.ProgressInteractor
import ru.alexbur.fintess_manager.feature.progress.domain.Weighing

internal data class ProgressViewState(
    val today: LocalDate,
    val progress: Progress? = null,
    val loading: Boolean = false,
    val input: String = "",
    val invalid: Boolean = false,
    val saving: Boolean = false,
)

internal class ProgressViewModel(
    private val interactor: ProgressInteractor,
    private val errorHandler: FitnessManagerErrorHandler,
    private val today: () -> LocalDate,
) : ViewModel() {
    private val state = MutableStateFlow(ProgressViewState(today()))
    val viewState = state.asStateFlow()

    private val events = MutableEventFlow()
    val viewEvent: EventFlow = events

    private var canOpenChart = false

    init {
        load()
    }

    fun load() {
        if (state.value.loading || state.value.progress != null) return
        state.update { it.copy(loading = true) }
        viewModelScope.launch {
            interactor.load().onSuccess { data ->
                state.update { it.copy(loading = false, progress = data, today = today()) }
            }.onFailure {
                state.update { it.copy(loading = false) }
                events.send(errorHandler.handleError(IllegalStateException("Не удалось загрузить прогресс", it)))
            }
        }
    }

    fun edit(input: String) {
        if (!state.value.saving) state.update { it.copy(input = input, invalid = false) }
    }

    fun save() {
        val current = state.value
        if (current.progress == null || current.saving) return
        val weight = parseTenths(current.input)
        if (weight == null) {
            state.update { it.copy(invalid = true) }
            return
        }
        val day = today()
        state.update { it.copy(saving = true) }
        viewModelScope.launch {
            interactor.save(Weighing(day, weight)).onSuccess { data ->
                state.value = ProgressViewState(day, progress = data)
                events.send(ShowSnackBar("Вес сохранён"))
            }.onFailure {
                state.update { it.copy(saving = false) }
                events.send(errorHandler.handleError(IllegalStateException("Не удалось сохранить вес", it)))
            }
        }
    }

    fun setActive(active: Boolean) {
        canOpenChart = active
        if (active) state.update { it.copy(today = today()) }
    }

    fun openChart() {
        if (!canOpenChart || state.value.saving) return
        if (events.trySend(Navigation(WeightChartRoute)).isSuccess) canOpenChart = false
    }
}
