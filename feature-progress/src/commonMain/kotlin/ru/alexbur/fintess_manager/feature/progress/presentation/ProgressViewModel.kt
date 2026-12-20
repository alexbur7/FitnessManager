package ru.alexbur.fintess_manager.feature.progress.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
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
import ru.alexbur.fintess_manager.network.domain.ErrorModel

internal data class ProgressViewState(
    val today: LocalDate,
    val progress: Progress? = null,
    val loading: Boolean = true,
    val loadFailed: Boolean = false,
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
    private var loadJob: Job? = null
    private var failedMeasurement: Weighing? = null

    // Обе страницы перечитывают прогресс при возврате на экран. Кэш предыдущей
    // страницы остаётся видимым до ответа, пока пользователь не меняет роль.
    fun setActive(active: Boolean) {
        canOpenChart = active
        if (active) {
            load()
        } else {
            loadJob?.cancel()
        }
    }

    fun load() {
        if (state.value.saving || loadJob?.isActive == true) return
        state.update { it.copy(loading = true, loadFailed = false, today = today()) }
        loadJob =
            viewModelScope.launch {
                val result = interactor.load()
                ensureActive()
                result
                    .onSuccess { data ->
                        state.update { it.copy(loading = false, progress = data) }
                    }.onFailure {
                        state.update { it.copy(loading = false, loadFailed = true) }
                        showError(it, "Не удалось загрузить прогресс")
                    }
            }
    }

    fun edit(input: String) {
        if (state.value.saving) return
        failedMeasurement = null
        state.update { it.copy(input = input, invalid = false) }
    }

    fun save() {
        val current = state.value
        if (current.progress == null || current.saving || current.loading) return
        val weight = parseTenths(current.input)
        if (weight == null) {
            state.update { it.copy(invalid = true) }
            return
        }
        // Повтор после обрыва связи даже за полночь должен обновить исходный день.
        val measurement = failedMeasurement ?: Weighing(today(), weight)
        state.update { it.copy(saving = true) }
        viewModelScope.launch {
            val result = interactor.save(measurement)
            ensureActive()
            result
                .onSuccess { data ->
                    failedMeasurement = null
                    state.value = ProgressViewState(today(), progress = data, loading = false)
                    events.send(ShowSnackBar("Вес сохранён"))
                }.onFailure {
                    failedMeasurement = measurement
                    state.update { it.copy(saving = false) }
                    showError(it, "Не удалось сохранить вес. Повторите попытку")
                }
        }
    }

    private suspend fun showError(
        error: Throwable,
        fallback: String,
    ) {
        val safeError = if (error is ErrorModel) error else IllegalStateException(fallback, error)
        events.send(errorHandler.handleError(safeError))
    }

    fun openChart() {
        if (!canOpenChart || state.value.saving || state.value.progress == null) return
        if (events.trySend(Navigation(WeightChartRoute)).isSuccess) canOpenChart = false
    }
}
