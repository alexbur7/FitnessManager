package ru.alexbur.fintess_manager.presentation.factory

import androidx.navigation.NavGraphBuilder
import ru.alexbur.fintess_manager.feature.login.presentation.navigation.LoginRoute
import ru.alexbur.fintess_manager.feature.login.presentation.navigation.LoginScreenFactory
import ru.alexbur.fintess_manager.navigation.Navigator
import ru.alexbur.fintess_manager.presentation.account.RoleRoute
import ru.alexbur.fintess_manager.presentation.account.RoleScreenFactory
import ru.alexbur.fintess_manager.presentation.main.navigation.MainRoute
import ru.alexbur.fintess_manager.presentation.main.navigation.MainScreenFactory

class AppComposeScreenFactory(
    private val builder: NavGraphBuilder,
) {
    fun create(
        navigator: Navigator,
        onSignedIn: () -> Unit,
    ) = with(builder) {
        create<LoginRoute>(navigator, LoginScreenFactory(onSignedIn))
        create<RoleRoute>(navigator, RoleScreenFactory())
        create<MainRoute>(navigator, MainScreenFactory())
    }
}
