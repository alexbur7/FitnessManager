package ru.alexbur.fintess_manager.feature.calendar.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.serialization.Serializable
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import ru.alexbur.fintess_manager.common_presentation.mvi.PopBackStack
import ru.alexbur.fintess_manager.feature.calendar.presentation.create.CreateWorkoutScreenContent
import ru.alexbur.fintess_manager.feature.calendar.presentation.create.CreateWorkoutViewModel
import ru.alexbur.fintess_manager.navigation.Navigator
import ru.alexbur.fintess_manager.navigation.Route
import ru.alexbur.fintess_manager.navigation.ScreenFactory

@Serializable
data class CreateWorkoutRoute(
    val dateIso: String,
) : Route

class CreateWorkoutScreenFactory : ScreenFactory<CreateWorkoutRoute> {
    @Composable
    override fun create(
        navigator: Navigator,
        route: CreateWorkoutRoute,
    ) {
        val model = koinViewModel<CreateWorkoutViewModel> { parametersOf(route.dateIso) }
        val state by model.viewState.collectAsStateWithLifecycle()
        LaunchedEffect(model) {
            model.viewEvent.collect { if (it is PopBackStack) navigator.popBackStack() }
        }
        CreateWorkoutScreenContent(state, model::obtainAction, navigator::popBackStack)
    }
}
