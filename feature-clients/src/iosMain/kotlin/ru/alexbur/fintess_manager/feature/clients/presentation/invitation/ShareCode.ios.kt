package ru.alexbur.fintess_manager.feature.clients.presentation.invitation

import androidx.compose.runtime.Composable
import androidx.compose.ui.interop.LocalUIViewController
import kotlinx.cinterop.ExperimentalForeignApi
import platform.UIKit.UIActivityViewController
import platform.UIKit.popoverPresentationController

@OptIn(ExperimentalForeignApi::class)
@Composable
internal actual fun rememberShareCode(): (String) -> Unit {
    val controller = LocalUIViewController.current
    return { code ->
        val activity =
            UIActivityViewController(
                activityItems = listOf("Код приглашения к тренеру в FitPro — $code"),
                applicationActivities = null,
            )
        activity.popoverPresentationController?.apply {
            sourceView = controller.view
            sourceRect = controller.view.bounds
        }
        controller.presentViewController(activity, animated = true, completion = null)
    }
}
