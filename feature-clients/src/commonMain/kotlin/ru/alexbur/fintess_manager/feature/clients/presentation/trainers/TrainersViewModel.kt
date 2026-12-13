package ru.alexbur.fintess_manager.feature.clients.presentation.trainers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import ru.alexbur.fintess_manager.common_presentation.EventFlow
import ru.alexbur.fintess_manager.common_presentation.MutableEventFlow
import ru.alexbur.fintess_manager.common_presentation.mvi.Navigation
import ru.alexbur.fintess_manager.common_presentation.utils.computeAvatarGradient
import ru.alexbur.fintess_manager.feature.clients.domain.interactor.RelationshipsInteractor
import ru.alexbur.fintess_manager.feature.clients.presentation.detail.computeInitials
import ru.alexbur.fintess_manager.feature.clients.presentation.detail.workoutCount
import ru.alexbur.fintess_manager.feature.clients.presentation.list.ClientItem
import ru.alexbur.fintess_manager.feature.clients.presentation.list.ClientsViewState

internal class TrainersViewModel(interactor: RelationshipsInteractor) : ViewModel() {
    private val query = MutableStateFlow("")
    private var canOpen = false
    private val events = MutableEventFlow()
    val viewEvent: EventFlow = events

    val viewState = combine(interactor.trainers, query) { trainers, input ->
        val rows = trainers.filter { it.name.contains(input.trim(), ignoreCase = true) }.map {
            ClientItem(
                id = it.relationshipId,
                initials = computeInitials(it.name),
                name = it.name,
                subtitle = workoutCount(it.totalWorkouts),
                avatarGradient = computeAvatarGradient(it.relationshipId),
            )
        }
        ClientsViewState(rows, rows.size, query = input)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ClientsViewState(emptyList(), 0, isLoading = true))

    fun search(input: String) {
        query.value = input
    }

    fun setVisible(visible: Boolean) {
        canOpen = visible
    }

    fun open(trainer: ClientItem) {
        if (!canOpen) return
        canOpen = false
        if (events.trySend(Navigation(TrainerDetailRoute(trainer.id))).isFailure) canOpen = true
    }
}
