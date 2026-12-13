package ru.alexbur.fintess_manager.presentation.app

import androidx.lifecycle.ViewModel
import ru.alexbur.fintess_manager.common_presentation.local.FitnessStore
import ru.alexbur.fintess_manager.navigation.Route
import ru.alexbur.fintess_manager.presentation.account.RoleRoute
import ru.alexbur.fintess_manager.presentation.main.navigation.MainRoute

internal class AppViewModel(store: FitnessStore) : ViewModel() {
    val startDestination: Route = if (store.role.value == null) RoleRoute else MainRoute
    val role = store.role
}
