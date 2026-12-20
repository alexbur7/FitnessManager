package ru.alexbur.fintess_manager.feature.clients.presentation.invitation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.alexbur.fintess_manager.common_presentation.mvi.ShowSnackBar
import ru.alexbur.fintess_manager.common_presentation.snackbar.LocalSnackbar
import ru.alexbur.fintess_manager.common_presentation.utils.computeAvatarGradient
import ru.alexbur.fintess_manager.feature.clients.presentation.detail.computeInitials
import ru.alexbur.fintess_manager.feature.clients.presentation.list.content.ClientAvatar
import ru.alexbur.fintess_manager.uikit.AppColors

@Composable
internal expect fun rememberShareCode(): (String) -> Unit

@Composable
internal fun InvitationSheet(
    viewModel: InvitationViewModel,
    onConnected: () -> Unit = {},
) {
    val state by viewModel.viewState.collectAsStateWithLifecycle()
    val snackbar = LocalSnackbar.current
    LaunchedEffect(viewModel) {
        viewModel.viewEvent.collect { event ->
            when (event) {
                Connected -> {
                    onConnected()
                    snackbar(ShowSnackBar.Settings("Тренер добавлен"))
                }

                is ShowSnackBar -> {
                    snackbar(event.settings)
                }
            }
        }
    }
    if (state == InvitationState.Hidden) return
    Dialog(onDismissRequest = viewModel::close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().imePadding(), contentAlignment = Alignment.BottomCenter) {
            Spacer(Modifier.matchParentSize().clickable(onClickLabel = "Закрыть", onClick = viewModel::close))
            Column(
                modifier =
                    Modifier
                        .widthIn(max = 520.dp)
                        .fillMaxWidth()
                        .background(AppColors.BgNavBar, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                        .verticalScroll(rememberScrollState())
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier
                        .size(64.dp, 40.dp)
                        .clickable(role = Role.Button, onClick = viewModel::close)
                        .semantics { contentDescription = "Закрыть" },
                    contentAlignment = Alignment.Center,
                ) {
                    Spacer(Modifier.size(44.dp, 4.dp).background(AppColors.TextMuted, RoundedCornerShape(2.dp)))
                }
                when (val sheet = state) {
                    InvitationState.Hidden -> Unit
                    is InvitationState.Invite -> InviteContent(sheet, viewModel::renew, viewModel::retryInvite)
                    is InvitationState.Connect -> ConnectContent(sheet, viewModel::edit, viewModel::confirm)
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.InviteContent(
    state: InvitationState.Invite,
    renew: () -> Unit,
    retry: () -> Unit,
) {
    val share = rememberShareCode()
    val clipboard = LocalClipboardManager.current
    val snackbar = LocalSnackbar.current
    Text("Пригласить клиента", color = AppColors.TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(6.dp))
    Text("Поделитесь кодом приглашения", color = AppColors.TextSecondary, fontSize = 13.sp)
    Spacer(Modifier.height(16.dp))
    if (state.loading) {
        CircularProgressIndicator(color = AppColors.Purple)
        return
    }
    if (state.error != null) {
        Text(state.error, color = AppColors.GradientRedOrangeStart)
        Spacer(Modifier.height(16.dp))
        PrimaryButton("Повторить", onClick = retry)
        return
    }
    if (state.code == null) {
        Text("Код ещё не создан", color = AppColors.TextSecondary)
        Spacer(Modifier.height(16.dp))
        PrimaryButton("Сгенерировать код", onClick = renew)
        return
    }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(AppColors.BgDayCell)
            .border(1.dp, AppColors.Purple, RoundedCornerShape(18.dp))
            .clickable(enabled = !state.expired, role = Role.Button, onClickLabel = "Скопировать код") {
                clipboard.setText(AnnotatedString(state.code))
                snackbar(ShowSnackBar.Settings("Код скопирован"))
            }.padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("КОД ПРИГЛАШЕНИЯ", color = AppColors.TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(state.code, color = AppColors.TextPrimary, fontSize = 36.sp, fontWeight = FontWeight.Bold)
        Text(state.validity, color = AppColors.TextSecondary, fontSize = 12.sp)
    }
    if (!state.expired) {
        Text(
            "Поделиться кодом",
            color = AppColors.PurpleEnd,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.clickable(role = Role.Button) { share(state.code) }.padding(16.dp),
        )
    }
    Spacer(Modifier.height(130.dp))
    PrimaryButton("Сгенерировать новый код", onClick = renew)
}

@Composable
private fun ColumnScope.ConnectContent(
    state: InvitationState.Connect,
    onInput: (String) -> Unit,
    onConfirm: () -> Unit,
) {
    val focus = LocalFocusManager.current
    LaunchedEffect(state.trainer) {
        if (state.trainer != null) focus.clearFocus()
    }
    Spacer(Modifier.height(40.dp))
    Text("Подключиться к тренеру", color = AppColors.TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(6.dp))
    Text("Введите код приглашения от тренера", color = AppColors.TextSecondary, fontSize = 13.sp)
    Spacer(Modifier.height(20.dp))
    Text("КОД ТРЕНЕРА", Modifier.align(Alignment.Start), color = AppColors.TextSecondary, fontSize = 10.sp)
    Spacer(Modifier.height(6.dp))
    val shape = RoundedCornerShape(16.dp)
    BasicTextField(
        value = state.input,
        enabled = !state.confirming,
        onValueChange = onInput,
        singleLine = true,
        cursorBrush = SolidColor(AppColors.Purple),
        textStyle = TextStyle(color = AppColors.TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold),
        modifier =
            Modifier
                .fillMaxWidth()
                .semantics { contentDescription = "Код тренера" }
                .background(AppColors.BgDayCell, shape)
                .border(1.dp, AppColors.Purple, shape)
                .padding(horizontal = 24.dp, vertical = 14.dp),
    )
    Spacer(Modifier.height(16.dp))
    if (state.searching) CircularProgressIndicator(color = AppColors.Purple)
    if (state.trainer != null) {
        Row(
            Modifier
                .fillMaxWidth()
                .background(AppColors.BgCard, shape)
                .border(1.dp, AppColors.BgCardBorder, shape)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ClientAvatar(computeInitials(state.trainer), computeAvatarGradient(state.input))
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(state.trainer, color = AppColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text(state.description, color = AppColors.TextSecondary, fontSize = 11.sp)
            }
            Text(
                "Найден",
                Modifier.background(AppColors.Green.copy(alpha = 0.1f), shape).padding(6.dp),
                color = AppColors.Green,
                fontSize = 11.sp,
            )
        }
    }
    if (state.error != null) {
        Text(state.error, color = AppColors.GradientRedOrangeStart, fontSize = 14.sp)
    }
    Spacer(Modifier.height(18.dp))
    when {
        state.confirming -> CircularProgressIndicator(color = AppColors.Purple)
        state.error != null && state.trainer == null -> PrimaryButton("Повторить") { onInput(state.input) }
        else -> PrimaryButton("Подключиться", enabled = state.trainer != null, onClick = onConfirm)
    }
    Spacer(Modifier.height(106.dp))
}

@Composable
private fun PrimaryButton(
    label: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.horizontalGradient(listOf(AppColors.Purple, AppColors.PurpleEnd)),
                alpha = if (enabled) 1f else 0.35f,
            ).clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    }
}
