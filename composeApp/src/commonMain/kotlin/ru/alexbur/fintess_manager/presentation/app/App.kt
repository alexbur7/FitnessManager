package ru.alexbur.fintess_manager.presentation.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.Button
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Scaffold
import androidx.compose.material.SnackbarHost
import androidx.compose.material.SnackbarHostState
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel
import ru.alexbur.fintess_manager.common_presentation.mvi.ShowSnackBar
import ru.alexbur.fintess_manager.common_presentation.snackbar.LocalSnackbar
import ru.alexbur.fintess_manager.presentation.factory.AppComposeScreenFactory
import ru.alexbur.fintess_manager.presentation.rememberNavigator
import ru.alexbur.fintess_manager.uikit.AppColors

@Composable
internal fun App(viewModel: AppViewModel = koinViewModel()) {
    MaterialTheme {
        val snackbarHostState = remember { SnackbarHostState() }
        val scope = rememberCoroutineScope()
        val showSnackbar = { settings: ShowSnackBar.Settings ->
            snackbarHostState.currentSnackbarData?.dismiss()
            scope.launch {
                snackbarHostState.showSnackbar(settings.message)
            }
            Unit
        }
        CompositionLocalProvider(LocalSnackbar provides showSnackbar) {
            Scaffold(
                modifier = Modifier.fillMaxWidth(),
                backgroundColor = AppColors.BgScreen,
                snackbarHost = {
                    Box(modifier = Modifier.fillMaxSize()) {
                        SnackbarHost(snackbarHostState, Modifier.align(Alignment.TopCenter))
                    }
                },
            ) {
                val startup by viewModel.startup.collectAsStateWithLifecycle()
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    when (val state = startup) {
                        StartupState.Loading -> {
                            CircularProgressIndicator(color = AppColors.Purple)
                        }

                        StartupState.Failed -> {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Не удалось загрузить профиль", color = AppColors.TextPrimary)
                                Button(onClick = viewModel::retry) { Text("Повторить") }
                            }
                        }

                        is StartupState.Ready -> {
                            key(state.start) {
                                val navController = rememberNavController()
                                val navigator = rememberNavigator(navController)
                                NavHost(navController, startDestination = state.start) {
                                    AppComposeScreenFactory(this).create(navigator, viewModel::signedIn)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
