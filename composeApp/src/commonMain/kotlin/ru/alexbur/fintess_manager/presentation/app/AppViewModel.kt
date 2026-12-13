package ru.alexbur.fintess_manager.presentation.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ru.alexbur.fintess_manager.domain.account.AccountInteractor
import ru.alexbur.fintess_manager.navigation.Route
import ru.alexbur.fintess_manager.presentation.account.RoleRoute
import ru.alexbur.fintess_manager.presentation.main.navigation.MainRoute

internal sealed interface StartupState {
    data object Loading : StartupState
    data object Failed : StartupState
    data class Ready(val start: Route) : StartupState
}

internal class AppViewModel(private val interactor: AccountInteractor) : ViewModel() {
    private val state = MutableStateFlow<StartupState>(StartupState.Loading)
    val startup = state.asStateFlow()

    init { load() }

    fun retry() {
        if (state.value == StartupState.Failed) load()
    }

    private fun load() {
        state.value = StartupState.Loading
        viewModelScope.launch {
            state.value = interactor.load().fold(
                onSuccess = { StartupState.Ready(if (it.activeRole == null) RoleRoute else MainRoute) },
                onFailure = { StartupState.Failed },
            )
        }
    }
}
