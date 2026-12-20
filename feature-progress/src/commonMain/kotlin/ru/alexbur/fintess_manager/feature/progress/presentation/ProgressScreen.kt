package ru.alexbur.fintess_manager.feature.progress.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.serialization.Serializable
import org.koin.compose.viewmodel.koinViewModel
import ru.alexbur.fintess_manager.common_presentation.mvi.Navigation
import ru.alexbur.fintess_manager.common_presentation.mvi.ShowSnackBar
import ru.alexbur.fintess_manager.common_presentation.snackbar.LocalSnackbar
import ru.alexbur.fintess_manager.navigation.Navigator
import ru.alexbur.fintess_manager.navigation.Route
import ru.alexbur.fintess_manager.navigation.ScreenFactory

@Serializable
data object ProgressRoute : Route

@Serializable
data object WeightChartRoute : Route

class ProgressScreenFactory : ScreenFactory<ProgressRoute> {
    @Composable
    override fun create(
        navigator: Navigator,
        route: ProgressRoute,
    ) {
        ProgressScreen(navigator, chart = false)
    }
}

class WeightChartScreenFactory : ScreenFactory<WeightChartRoute> {
    @Composable
    override fun create(
        navigator: Navigator,
        route: WeightChartRoute,
    ) {
        ProgressScreen(navigator, chart = true)
    }
}

@Composable
private fun ProgressScreen(
    navigator: Navigator,
    chart: Boolean,
    viewModel: ProgressViewModel = koinViewModel(),
) {
    val state by viewModel.viewState.collectAsStateWithLifecycle()
    val showSnackbar = LocalSnackbar.current
    LifecycleResumeEffect(viewModel) {
        viewModel.setActive(true)
        onPauseOrDispose { viewModel.setActive(false) }
    }
    LaunchedEffect(viewModel, navigator) {
        viewModel.viewEvent.collect { event ->
            when (event) {
                is Navigation -> navigator.navigateTo(event.route)
                is ShowSnackBar -> showSnackbar(event.settings)
            }
        }
    }
    ProgressScreenContent(
        state = state,
        chart = chart,
        onEdit = viewModel::edit,
        onSave = viewModel::save,
        onRetry = viewModel::load,
        onOpenChart = viewModel::openChart,
        onBack = navigator::popBackStack,
    )
}
