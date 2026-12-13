package ru.alexbur.fintess_manager.feature.clients.presentation.trainers

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.serialization.Serializable
import org.koin.compose.viewmodel.koinViewModel
import ru.alexbur.fintess_manager.common_presentation.mvi.Navigation
import ru.alexbur.fintess_manager.feature.clients.presentation.detail.ClientTrainingsScreen
import ru.alexbur.fintess_manager.feature.clients.presentation.invitation.InvitationSheet
import ru.alexbur.fintess_manager.feature.clients.presentation.invitation.InvitationViewModel
import ru.alexbur.fintess_manager.feature.clients.presentation.list.content.ClientsScreenContent
import ru.alexbur.fintess_manager.navigation.Navigator
import ru.alexbur.fintess_manager.navigation.Route
import ru.alexbur.fintess_manager.navigation.ScreenFactory

@Serializable
data object TrainersRoute : Route

@Serializable
data class TrainerDetailRoute(val relationshipId: String) : Route

class TrainersScreenFactory : ScreenFactory<TrainersRoute> {
    @Composable
    override fun create(navigator: Navigator, route: TrainersRoute) {
        TrainersScreen(navigator)
    }
}

class TrainerDetailScreenFactory : ScreenFactory<TrainerDetailRoute> {
    @Composable
    override fun create(navigator: Navigator, route: TrainerDetailRoute) {
        ClientTrainingsScreen(navigator, route.relationshipId, trainerProfile = true)
    }
}

@Composable
internal fun TrainersScreen(
    navigator: Navigator,
    viewModel: TrainersViewModel = koinViewModel(),
    invitation: InvitationViewModel = koinViewModel(),
) {
    val state by viewModel.viewState.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel) {
        viewModel.setVisible(true)
        onPauseOrDispose { viewModel.setVisible(false) }
    }
    LaunchedEffect(viewModel) {
        viewModel.viewEvent.collect { if (it is Navigation) navigator.navigateTo(it.route) }
    }
    ClientsScreenContent(
        state = state,
        onSearch = viewModel::search,
        onClientClick = viewModel::open,
        onInvite = invitation::showConnect,
        trainers = true,
        onLoadNextPage = {},
        onRetry = {},
    )
    InvitationSheet(invitation, onConnected = { viewModel.search("") })
}
