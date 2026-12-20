package ru.alexbur.fintess_manager

import androidx.compose.ui.window.ComposeUIViewController
import ru.alexbur.fintess_manager.presentation.app.App

fun MainViewController() =
    ComposeUIViewController {
        App()
    }
