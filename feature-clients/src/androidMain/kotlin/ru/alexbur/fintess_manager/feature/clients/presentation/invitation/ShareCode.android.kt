package ru.alexbur.fintess_manager.feature.clients.presentation.invitation

import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

@Composable
internal actual fun rememberShareCode(): (String) -> Unit {
    val context = LocalContext.current
    return { code ->
        val intent =
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, "Код приглашения к тренеру в FitPro — $code")
            }
        context.startActivity(Intent.createChooser(intent, "Поделиться кодом"))
    }
}
