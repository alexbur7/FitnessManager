package ru.alexbur.fintess_manager.presentation.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ru.alexbur.fintess_manager.common_presentation.mediators.PreferenceMediator
import ru.alexbur.fintess_manager.di.SessionExpiry
import ru.alexbur.fintess_manager.domain.account.AccountInteractor
import ru.alexbur.fintess_manager.feature.login.presentation.navigation.LoginRoute
import ru.alexbur.fintess_manager.navigation.Route
import ru.alexbur.fintess_manager.presentation.account.RoleRoute
import ru.alexbur.fintess_manager.presentation.main.navigation.MainRoute

internal sealed interface StartupState {
    data object Loading : StartupState

    data object Failed : StartupState

    data class Ready(
        val start: Route,
    ) : StartupState
}

internal class AppViewModel(
    private val interactor: AccountInteractor,
    private val preferences: PreferenceMediator,
    sessionExpiry: SessionExpiry,
) : ViewModel() {
    private val state = MutableStateFlow<StartupState>(StartupState.Loading)
    val startup = state.asStateFlow()
    private var loadJob: Job? = null

    init {
        viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
            sessionExpiry.invalidations.collect {
                loadJob?.cancel()
                state.value = StartupState.Ready(LoginRoute)
            }
        }
        load()
    }

    fun retry() {
        if (state.value == StartupState.Failed) load()
    }

    fun signedIn() {
        if (state.value == StartupState.Ready(LoginRoute)) load()
    }

    private fun load() {
        if (preferences.accessToken.isBlank()) {
            state.value = StartupState.Ready(LoginRoute)
            return
        }
        state.value = StartupState.Loading
        loadJob =
            viewModelScope.launch {
                state.value =
                    interactor.load().fold(
                        onSuccess = { StartupState.Ready(if (it.activeRole == null) RoleRoute else MainRoute) },
                        onFailure = {
                            if (preferences.accessToken.isBlank()) StartupState.Ready(LoginRoute) else StartupState.Failed
                        },
                    )
            }
    }
}
