package ru.alexbur.fintess_manager.feature.clients.presentation.list

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.serialization.Serializable
import org.koin.compose.viewmodel.koinViewModel
import ru.alexbur.fintess_manager.common_presentation.mvi.Navigation
import ru.alexbur.fintess_manager.common_presentation.mvi.ShowSnackBar
import ru.alexbur.fintess_manager.common_presentation.snackbar.LocalSnackbar
import ru.alexbur.fintess_manager.feature.clients.presentation.invitation.InvitationSheet
import ru.alexbur.fintess_manager.feature.clients.presentation.invitation.InvitationViewModel
import ru.alexbur.fintess_manager.feature.clients.presentation.list.content.ClientsScreenContent
import ru.alexbur.fintess_manager.navigation.Navigator
import ru.alexbur.fintess_manager.navigation.Route
import ru.alexbur.fintess_manager.navigation.ScreenFactory

@Composable
internal fun ClientsScreen(
    navigator: Navigator,
    viewModel: DirectoryViewModel,
    trainers: Boolean = false,
    invitation: InvitationViewModel = koinViewModel(),
) {
    val state by viewModel.viewState.collectAsStateWithLifecycle()
    val showSnackbar = LocalSnackbar.current
    LifecycleResumeEffect(viewModel) {
        viewModel.onListResumed()
        onPauseOrDispose { viewModel.onListPaused() }
    }
    LaunchedEffect(viewModel) {
        viewModel.viewEvent.collect { event ->
            when (event) {
                is ShowSnackBar -> showSnackbar(event.settings)
                is Navigation -> navigator.navigateTo(event.route)
            }
        }
    }
    ClientsScreenContent(
        state = state,
        onLoadNextPage = viewModel::loadNextPage,
        onRetry = viewModel::retry,
        onClientClick = viewModel::onClientClicked,
        onSearch = viewModel::search,
        trainers = trainers,
        onInvite = if (trainers) invitation::showConnect else invitation::showInvite,
    )
    InvitationSheet(invitation, onConnected = viewModel::resetFilterAndReload)
}

@Serializable
data object ClientsRoute : Route

class ClientsScreenFactory : ScreenFactory<ClientsRoute> {
    @NonRestartableComposable
    @Composable
    override fun create(
        navigator: Navigator,
        route: ClientsRoute,
    ) {
        ClientsScreen(navigator, koinViewModel<ClientsViewModel>())
    }
}
