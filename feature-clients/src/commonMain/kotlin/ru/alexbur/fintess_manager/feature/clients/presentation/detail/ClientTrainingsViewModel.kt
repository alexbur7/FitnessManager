package ru.alexbur.fintess_manager.feature.clients.presentation.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import ru.alexbur.fintess_manager.common_presentation.EventFlow
import ru.alexbur.fintess_manager.common_presentation.MutableEventFlow
import ru.alexbur.fintess_manager.common_presentation.error_handler.FitnessManagerErrorHandler
import ru.alexbur.fintess_manager.common_presentation.utils.computeAvatarGradient
import ru.alexbur.fintess_manager.feature.clients.domain.interactor.ClientTrainingsInteractor
import ru.alexbur.fintess_manager.feature.clients.domain.models.ClientDetail
import ru.alexbur.fintess_manager.feature.clients.domain.models.ClientTraining
import ru.alexbur.fintess_manager.feature.clients.domain.models.ClientTrainingStatus
import ru.alexbur.fintess_manager.feature.clients.domain.models.TrainerDetail

internal class ClientTrainingsViewModel(
    private val relationshipId: String,
    private val interactor: ClientTrainingsInteractor,
    private val errorHandler: FitnessManagerErrorHandler,
    trainerProfile: Boolean = false,
    private val timeZone: TimeZone = TimeZone.currentSystemDefault(),
) : ViewModel() {
    private val dayNames = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")

    private val today =
        Clock.System
            .now()
            .toLocalDateTime(timeZone)
            .date
    private val monday = today.minus(today.dayOfWeek.ordinal, DateTimeUnit.DAY)

    // Без NextWeek/PreviousWeek (см. plan.md) неделя фиксирована на момент создания ViewModel.
    private val weekDays: List<TrainingDay> =
        (0..6).map { i ->
            val date = monday.plus(i, DateTimeUnit.DAY)
            TrainingDay(
                name = dayNames[i],
                number = date.dayOfMonth,
                isToday = date == today,
                date = date,
            )
        }

    private val _viewState =
        MutableStateFlow(
            ClientTrainingsViewState(
                clientName = "",
                trainerProfile = trainerProfile,
                initials = "",
                avatarGradient = computeAvatarGradient(relationshipId),
                days = weekDays,
                selectedDayNumber = today.dayOfMonth,
            ),
        )
    val viewState: StateFlow<ClientTrainingsViewState> = _viewState.asStateFlow()

    private val _viewEvent = MutableEventFlow()
    val viewEvent: EventFlow = _viewEvent

    private var detailJob: Job? = null
    private var trainingsJob: Job? = null

    private var resumedOnce = false

    init {
        loadClientDetail()
        loadTrainings(today.dayOfMonth)
    }

    fun onResumed() {
        if (resumedOnce) {
            loadClientDetail()
            loadTrainings(_viewState.value.selectedDayNumber)
        }
        resumedOnce = true
    }

    fun obtainAction(action: ClientTrainingsAction) {
        when (action) {
            is ClientTrainingsAction.DaySelected -> loadTrainings(action.dayNumber)
            ClientTrainingsAction.Retry -> loadClientDetail()
            ClientTrainingsAction.RetryTrainings -> loadTrainings(_viewState.value.selectedDayNumber)
        }
    }

    private fun loadClientDetail() {
        _viewState.update { it.copy(isDetailLoading = true, isDetailError = false) }
        detailJob?.cancel()
        detailJob =
            viewModelScope.launch {
                val result = interactor.getDetail(relationshipId)
                ensureActive()
                result
                    .onSuccess { detail ->
                        _viewState.update {
                            val profile =
                                it.copy(
                                    clientName = detail.name,
                                    initials = computeInitials(detail.name),
                                    isDetailLoading = false,
                                    isDetailError = false,
                                    clientSinceText = formatClientSince(detail.clientSince),
                                    remainingWorkouts = detail.remainingWorkouts,
                                    workoutsStatusText = detail.workoutsStatus,
                                )
                            when (detail) {
                                is ClientDetail -> {
                                    profile.copy(
                                        weightText = formatWeight(detail.weightKg),
                                        heightText = detail.heightCm.toString(),
                                        ageText = countText(detail.age, "год", "года", "лет"),
                                    )
                                }

                                is TrainerDetail -> {
                                    profile.copy(
                                        togetherText = formatTogether(detail.clientSince, today),
                                        totalText = workoutCount(detail.totalWorkouts),
                                    )
                                }
                            }
                        }
                    }.onFailure { error: Throwable ->
                        _viewState.update { it.copy(isDetailLoading = false, isDetailError = true) }
                        _viewEvent.send(errorHandler.handleError(error))
                    }
            }
    }

    private fun loadTrainings(dayNumber: Int) {
        val day = weekDays.find { it.number == dayNumber } ?: return
        trainingsJob?.cancel()
        _viewState.update {
            it.copy(
                selectedDayNumber = day.number,
                trainings = emptyList(),
                sectionTitle = "",
                isTrainingsLoading = true,
                isTrainingsError = false,
            )
        }
        trainingsJob =
            viewModelScope.launch {
                val result = interactor.getTrainings(relationshipId, day.date.toString())
                ensureActive()
                result
                    .onSuccess { trainings ->
                        _viewState.update {
                            it.copy(
                                trainings = trainings.map { training -> training.toClientTrainingItem() },
                                sectionTitle =
                                    buildSectionTitle(
                                        count = trainings.size,
                                        isToday = day.isToday,
                                        dayName = day.name,
                                    ),
                                isTrainingsLoading = false,
                                isTrainingsError = false,
                            )
                        }
                    }.onFailure { error: Throwable ->
                        _viewState.update { it.copy(isTrainingsLoading = false, isTrainingsError = true) }
                        _viewEvent.send(errorHandler.handleError(error))
                    }
            }
    }

    private fun ClientTraining.toClientTrainingItem() =
        ClientTrainingItem(
            id = id,
            timeRange = "$startTime — $endTime",
            subtitle = "$title - $durationMinutes минут",
            status =
                when (status) {
                    ClientTrainingStatus.ACTIVE -> TrainingStatus.Active
                    ClientTrainingStatus.SOON -> TrainingStatus.Soon
                },
        )
}
