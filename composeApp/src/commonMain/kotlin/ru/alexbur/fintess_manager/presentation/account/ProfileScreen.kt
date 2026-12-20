package ru.alexbur.fintess_manager.presentation.account

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.AlertDialog
import androidx.compose.material.Button
import androidx.compose.material.LinearProgressIndicator
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.Switch
import androidx.compose.material.SwitchDefaults
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.darkColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.koin.compose.viewmodel.koinViewModel
import ru.alexbur.fintess_manager.common_presentation.session.ActiveRole
import ru.alexbur.fintess_manager.navigation.Navigator
import ru.alexbur.fintess_manager.navigation.Route
import ru.alexbur.fintess_manager.navigation.ScreenFactory
import ru.alexbur.fintess_manager.uikit.AppColors

private val months =
    listOf(
        "января",
        "февраля",
        "марта",
        "апреля",
        "мая",
        "июня",
        "июля",
        "августа",
        "сентября",
        "октября",
        "ноября",
        "декабря",
    )

@Composable
internal fun ProfileScreen(model: ProfileViewModel = koinViewModel()) {
    val state by model.viewState.collectAsStateWithLifecycle()
    ProfileScreenContent(state, model::changeRole, model::setNotifications, model::save, model::edit)
}

@Composable
internal fun ProfileScreenContent(
    state: ProfileState,
    onChangeRole: () -> Unit,
    onNotify: (Boolean) -> Unit,
    onSave: (String, String) -> Unit,
    onEdit: (Boolean) -> Unit,
) {
    val trainer = state.role == ActiveRole.Trainer
    Box(Modifier.fillMaxSize().background(AppColors.BgScreen), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier
                .widthIn(max = 540.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(70.dp).background(accentGradient, RoundedCornerShape(22.dp)), Alignment.Center) {
                    Text(state.initials, fontSize = 25.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(state.name, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = AppColors.TextPrimary)
                    Text(state.email, fontSize = 13.sp, color = AppColors.TextSecondary)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (trainer) "Тренер" else "Клиент",
                        modifier =
                            Modifier
                                .background(AppColors.PurpleTabActive, RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 3.dp),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.PurpleEnd,
                    )
                }
            }
            if (state.canChangeRole) {
                ProfileSection("РЕЖИМ") {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .toggleable(trainer, enabled = !state.saving, role = Role.Switch) { onChangeRole() }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ProfileSwitch(trainer)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Режим тренера", color = AppColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text(
                                if (trainer) "Расписание и клиенты" else "Мои тренеры и прогресс",
                                color = AppColors.TextSecondary,
                                fontSize = 12.sp,
                            )
                        }
                    }
                }
            }
            ProfileSection("ЛИЧНЫЕ ДАННЫЕ") {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clickable(
                            enabled = !state.saving,
                            role = Role.Button,
                            onClickLabel = "Изменить личные данные",
                        ) {
                            onEdit(true)
                        }.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ProfileValue("ФИО", state.fullName.ifBlank { "Не указано" })
                    ProfileValue(
                        "ДАТА РОЖДЕНИЯ",
                        state.birthday?.run {
                            "$dayOfMonth ${months[monthNumber - 1]} $year"
                        } ?: "Не указана",
                    )
                }
            }
            ProfileSection("НАСТРОЙКИ") {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .toggleable(
                            state.notifications,
                            enabled = !state.saving,
                            role = Role.Switch,
                            onValueChange = onNotify,
                        ).padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Уведомления", Modifier.weight(1f), color = AppColors.TextPrimary, fontSize = 15.sp)
                    ProfileSwitch(state.notifications)
                }
            }
            if (state.saving) LinearProgressIndicator(Modifier.fillMaxWidth(), color = AppColors.Purple)
            if (!state.editing) state.error?.let { Text(it, color = AppColors.GradientRedOrangeStart) }
        }
    }
    if (state.editing) EditProfile(state, onSave) { onEdit(false) }
}

@Composable
private fun ProfileSwitch(checked: Boolean) {
    Switch(
        checked = checked,
        onCheckedChange = null,
        colors =
            SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = AppColors.Purple,
                checkedTrackAlpha = 1f,
                uncheckedThumbColor = AppColors.TextSecondary,
                uncheckedTrackColor = AppColors.TextMuted,
            ),
    )
}

@Composable
private fun ProfileSection(
    title: String,
    content: @Composable () -> Unit,
) {
    Spacer(Modifier.height(20.dp))
    Text(title, fontSize = 11.sp, color = AppColors.TextSecondary, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(6.dp))
    Box(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(AppColors.BgCard),
        contentAlignment = Alignment.CenterStart,
    ) { content() }
}

@Composable
private fun ProfileValue(
    label: String,
    value: String,
) {
    Column {
        Text(label, color = AppColors.TextSecondary, fontSize = 10.sp)
        Spacer(Modifier.height(4.dp))
        Text(
            value,
            Modifier
                .fillMaxWidth()
                .background(AppColors.BgDayCell, RoundedCornerShape(10.dp))
                .padding(horizontal = 16.dp, vertical = 10.dp),
            color = AppColors.TextPrimary,
            fontSize = 14.sp,
        )
    }
}

@Composable
private fun EditProfile(
    state: ProfileState,
    onSave: (String, String) -> Unit,
    close: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(state.fullName) }
    var birthday by rememberSaveable {
        mutableStateOf(
            state.birthday
                ?.toString()
                ?.split("-")
                ?.reversed()
                ?.joinToString(".")
                .orEmpty(),
        )
    }
    MaterialTheme(colors = darkColors(primary = AppColors.PurpleEnd, surface = AppColors.BgCard)) {
        AlertDialog(
            onDismissRequest = close,
            title = { Text("Личные данные") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    OutlinedTextField(name, { name = it }, label = { Text("ФИО") }, enabled = !state.saving, singleLine = true)
                    OutlinedTextField(
                        birthday,
                        { birthday = it },
                        label = { Text("Дата рождения · ДД.ММ.ГГГГ") },
                        enabled = !state.saving,
                        singleLine = true,
                    )
                    state.error?.let { Text(it, color = AppColors.GradientRedOrangeStart) }
                }
            },
            confirmButton = {
                TextButton(enabled = !state.saving, onClick = { onSave(name, birthday) }) {
                    Text(if (state.saving) "Сохранение…" else "Сохранить")
                }
            },
            dismissButton = { TextButton(enabled = !state.saving, onClick = close) { Text("Отмена") } },
        )
    }
}

@Preview
@Composable
private fun ProfilePreview() {
    ProfileScreenContent(
        ProfileState(ActiveRole.Trainer, "Петров Иван Сергеевич", LocalDate(1990, 3, 15), true, "", true),
        {},
        {},
        { _, _ -> },
        {},
    )
}

@Serializable
internal data object ProfileRoute : Route

internal class ProfileScreenFactory : ScreenFactory<ProfileRoute> {
    @Composable
    override fun create(
        navigator: Navigator,
        route: ProfileRoute,
    ) {
        ProfileScreen()
    }
}
