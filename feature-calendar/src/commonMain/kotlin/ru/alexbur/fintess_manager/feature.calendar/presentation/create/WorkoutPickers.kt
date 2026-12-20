package ru.alexbur.fintess_manager.feature.calendar.presentation.create

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import ru.alexbur.fintess_manager.common_presentation.AvatarGradient
import ru.alexbur.fintess_manager.common_presentation.utils.computeAvatarGradient
import ru.alexbur.fintess_manager.feature.calendar.domain.models.ClientOption
import ru.alexbur.fintess_manager.feature.calendar.presentation.weekDays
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

internal fun formatDate(date: LocalDate): String =
    "${weekDays[date.dayOfWeek.ordinal]}, ${date.dayOfMonth} ${months[date.monthNumber - 1]} ${date.year}"

@Composable
private fun PickerDialog(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth()
                .background(AppColors.BgCard, fieldShape)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(title, fontSize = 17.sp, color = AppColors.TextPrimary, fontWeight = FontWeight.Bold)
            content()
            TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                Text("Закрыть", color = AppColors.TextSecondary)
            }
        }
    }
}

@Composable
internal fun ClientPicker(
    state: ClientPickerState,
    onAction: (CreateAction) -> Unit,
) {
    PickerDialog("Выберите клиента", { onAction(CreateAction.ClosePicker) }) {
        Input(state.query, "Поиск клиентов", "Поиск клиентов…", Modifier.fillMaxWidth().field()) {
            onAction(CreateAction.Search(it))
        }
        LazyColumn(Modifier.weight(1f, fill = false)) {
            items(state.clients, key = { it.relationshipId }) { client ->
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Button) { onAction(CreateAction.PickClient(client.relationshipId)) }
                        .padding(vertical = 10.dp),
                ) {
                    ClientRow(client)
                }
            }
            item {
                when {
                    state.loading -> {
                        CircularProgressIndicator(Modifier.size(24.dp), color = AppColors.Purple)
                    }

                    state.error != null -> {
                        Column {
                            Text(state.error, color = AppColors.GradientRedOrangeStart)
                            TextButton(onClick = { onAction(CreateAction.LoadPage) }) {
                                Text("Повторить", color = AppColors.TextPrimary)
                            }
                        }
                    }

                    state.clients.isEmpty() -> {
                        Text(
                            if (state.query.isBlank()) "Пока нет клиентов" else "Никого не нашли",
                            color = AppColors.TextSecondary,
                        )
                    }

                    state.hasMore -> {
                        TextButton(onClick = { onAction(CreateAction.LoadPage) }) {
                            Text("Загрузить ещё", color = AppColors.TextPrimary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ClientRow(client: ClientOption) {
    val colors =
        when (computeAvatarGradient(client.relationshipId)) {
            AvatarGradient.Purple -> listOf(AppColors.Purple, AppColors.PurpleEnd)
            AvatarGradient.RedOrange -> listOf(AppColors.GradientRedOrangeStart, AppColors.GradientRedOrangeEnd)
            AvatarGradient.GreenBlue -> listOf(AppColors.Green, Color(0xFF4F8EF7))
            AvatarGradient.PurplePink -> listOf(AppColors.PurpleEnd, Color(0xFFEC4899))
        }
    val initials =
        client.name
            .split(" ")
            .take(2)
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
            .joinToString("")
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(34.dp).background(Brush.horizontalGradient(colors), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) { Text(initials, fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.Bold) }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(client.name, fontSize = 15.sp, color = AppColors.TextPrimary, fontWeight = FontWeight.Bold)
            Text("Осталось тренировок — ${client.remainingWorkouts}", fontSize = 11.sp, color = AppColors.TextSecondary)
        }
    }
}

@Composable
internal fun DatePicker(
    date: LocalDate,
    onDismiss: () -> Unit,
    onPick: (LocalDate) -> Unit,
) {
    var week by remember(date) { mutableStateOf(date.week()) }
    PickerDialog("Выберите дату", onDismiss) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = { week = week.first().plus(-7, DateTimeUnit.DAY).week() }) {
                Text("‹ Неделя", color = AppColors.TextSecondary)
            }
            TextButton(onClick = { week = week.first().plus(7, DateTimeUnit.DAY).week() }) {
                Text("Неделя ›", color = AppColors.TextSecondary)
            }
        }
        LazyColumn(Modifier.weight(1f, fill = false)) {
            items(week) { day ->
                Text(
                    formatDate(day),
                    Modifier
                        .fillMaxWidth()
                        .background(if (day == date) AppColors.PurpleTabActive else Color.Transparent, fieldShape)
                        .clickable(role = Role.Button) { onPick(day) }
                        .padding(14.dp),
                    color = AppColors.TextPrimary,
                )
            }
        }
    }
}
