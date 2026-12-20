package ru.alexbur.fintess_manager.feature.clients.presentation.trainers

import androidx.compose.runtime.Composable
import kotlinx.serialization.Serializable
import org.koin.compose.viewmodel.koinViewModel
import ru.alexbur.fintess_manager.feature.clients.presentation.detail.ClientTrainingsScreen
import ru.alexbur.fintess_manager.feature.clients.presentation.list.ClientsScreen
import ru.alexbur.fintess_manager.navigation.Navigator
import ru.alexbur.fintess_manager.navigation.Route
import ru.alexbur.fintess_manager.navigation.ScreenFactory

@Serializable
data object TrainersRoute : Route

@Serializable
data class TrainerDetailRoute(
    val relationshipId: String,
) : Route

class TrainersScreenFactory : ScreenFactory<TrainersRoute> {
    @Composable
    override fun create(
        navigator: Navigator,
        route: TrainersRoute,
    ) {
        ClientsScreen(navigator, koinViewModel<TrainersViewModel>(), trainers = true)
    }
}

class TrainerDetailScreenFactory : ScreenFactory<TrainerDetailRoute> {
    @Composable
    override fun create(
        navigator: Navigator,
        route: TrainerDetailRoute,
    ) {
        ClientTrainingsScreen(navigator, route.relationshipId, trainerProfile = true)
    }
}
