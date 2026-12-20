package ru.alexbur.fintess_manager

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.tooling.preview.Preview
import ru.alexbur.fintess_manager.presentation.app.App
import ru.alexbur.fintess_manager.uikit.AppColors

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AppColors.BgScreen.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(AppColors.BgNavBar.toArgb()),
        )
        setContent {
            Box(Modifier.background(AppColors.BgScreen).systemBarsPadding()) {
                App()
            }
        }
    }
}

@Preview
@Composable
private fun AppAndroidPreview() {
    App()
}
