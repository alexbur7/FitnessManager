package ru.alexbur.fintess_manager.presentation.account

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.RadioButton
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.serialization.Serializable
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.koin.compose.viewmodel.koinViewModel
import ru.alexbur.fintess_manager.common_presentation.mvi.Navigation
import ru.alexbur.fintess_manager.common_presentation.mvi.ShowSnackBar
import ru.alexbur.fintess_manager.common_presentation.session.ActiveRole
import ru.alexbur.fintess_manager.common_presentation.snackbar.LocalSnackbar
import ru.alexbur.fintess_manager.navigation.Navigator
import ru.alexbur.fintess_manager.navigation.Route
import ru.alexbur.fintess_manager.navigation.ScreenFactory
import ru.alexbur.fintess_manager.uikit.AppColors

@Serializable
internal data object RoleRoute : Route

internal class RoleScreenFactory : ScreenFactory<RoleRoute> {
    @Composable
    override fun create(
        navigator: Navigator,
        route: RoleRoute,
    ) {
        val model = koinViewModel<RoleViewModel>()
        val selected by model.selection.collectAsStateWithLifecycle()
        val busy by model.busy.collectAsStateWithLifecycle()
        val snackbar = LocalSnackbar.current
        LaunchedEffect(model) {
            model.viewEvent.collect { event ->
                if (event is ShowSnackBar) snackbar(event.settings)
                if (event is Navigation) navigator.navigateTo(event.route, event.clearRoute)
            }
        }
        RoleScreenContent(selected, model::select, model::confirm, model.roles, busy)
    }
}

internal val accentGradient = Brush.horizontalGradient(listOf(AppColors.Purple, AppColors.PurpleEnd))

@Composable
internal fun RoleScreenContent(
    selected: ActiveRole,
    onSelect: (ActiveRole) -> Unit,
    onConfirm: () -> Unit,
    roles: List<ActiveRole> = ActiveRole.entries,
    busy: Boolean = false,
) {
    BoxWithConstraints(Modifier.fillMaxSize().background(AppColors.BgScreen), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = (maxHeight * 0.12f).coerceAtMost(110.dp), bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Кто вы?", fontWeight = FontWeight.Bold, color = AppColors.TextPrimary, fontSize = 26.sp)
            Spacer(Modifier.height(8.dp))
            Text(
                "Выберите роль. Её можно изменить позже.",
                color = AppColors.TextSecondary,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(28.dp))
            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                roles.forEach { role ->
                    val trainer = role == ActiveRole.Trainer
                    val checked = role == selected
                    val shape = RoundedCornerShape(20.dp)
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 120.dp)
                            .clip(shape)
                            .background(if (checked) AppColors.PurpleTabActive else AppColors.BgCard)
                            .border(1.dp, if (checked) AppColors.Purple else AppColors.BgCardBorder, shape)
                            .selectable(checked, enabled = !busy, role = Role.RadioButton) { onSelect(role) }
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(Modifier.size(52.dp).background(AppColors.PurpleTabActive, RoundedCornerShape(14.dp)))
                        Column(Modifier.weight(1f).padding(top = 5.dp)) {
                            Text(
                                if (trainer) "Я тренер" else "Я клиент",
                                fontSize = 20.sp,
                                color = AppColors.TextPrimary,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                if (trainer) "Веду клиентов, составляю программы" else "Занимаюсь с тренером, слежу за прогрессом",
                                color = AppColors.TextSecondary,
                                fontSize = 13.sp,
                            )
                        }
                        if (checked) {
                            Box(
                                Modifier.size(26.dp).background(accentGradient, RoundedCornerShape(13.dp)),
                                contentAlignment = Alignment.Center,
                            ) { Text("✓", color = Color.White) }
                        }
                    }
                }
            }
            Spacer(Modifier.height(26.dp))
            Button(
                onClick = onConfirm,
                enabled = !busy,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).background(accentGradient, RoundedCornerShape(14.dp)),
                colors = ButtonDefaults.buttonColors(backgroundColor = Color.Transparent, contentColor = Color.White),
                elevation = null,
                shape = RoundedCornerShape(14.dp),
            ) {
                if (busy) {
                    CircularProgressIndicator(Modifier.size(24.dp), color = Color.White)
                } else {
                    Text(
                        if (selected == ActiveRole.Trainer) "Продолжить как тренер" else "Продолжить как клиент",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun RolePreview() = RoleScreenContent(ActiveRole.Client, {}, {})
