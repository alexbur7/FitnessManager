package ru.alexbur.fintess_manager.feature.calendar.presentation.content

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.IconButton
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.alexbur.fintess_manager.common_presentation.session.ActiveRole
import ru.alexbur.fintess_manager.feature.calendar.presentation.CalendarDay
import ru.alexbur.fintess_manager.feature.calendar.presentation.WorkoutItem
import ru.alexbur.fintess_manager.feature.calendar.presentation.WorkoutStatus
import ru.alexbur.fintess_manager.uikit.AppColors

internal val SelectedDayGradient =
    Brush.horizontalGradient(
        colors = listOf(AppColors.Purple, AppColors.PurpleEnd),
    )

@Composable
internal fun ScreenTitle(
    onPreviousWeek: () -> Unit,
    onNextWeek: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "Мои тренировки",
            modifier = Modifier.weight(1f),
            color = AppColors.TextPrimary,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
        )
        WeekButton("‹", "Предыдущая неделя", onPreviousWeek)
        WeekButton("›", "Следующая неделя", onNextWeek)
    }
}

@Composable
private fun WeekButton(
    label: String,
    description: String,
    onClick: () -> Unit,
) {
    IconButton(
        modifier = Modifier.size(36.dp).semantics { contentDescription = description },
        onClick = onClick,
    ) {
        Text(label, color = AppColors.TextSecondary, fontSize = 24.sp)
    }
}

@Composable
internal fun RoleBadge(role: ActiveRole) {
    val color = if (role == ActiveRole.Trainer) AppColors.Purple else Color(0xFF4F8EF7)
    Box(
        modifier =
            Modifier
                .background(
                    color = color.copy(alpha = 0.13f),
                    shape = RoundedCornerShape(9.dp),
                ).padding(horizontal = 8.dp, vertical = 2.dp),
    ) {
        Text(
            text = if (role == ActiveRole.Trainer) "Тренер" else "Клиент",
            color = color,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
internal fun WeekNavigation(
    days: List<CalendarDay>,
    selectedDayNumber: Int,
    onDaySelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (days.isEmpty()) return
    BoxWithConstraints(modifier = modifier) {
        val cellWidth = LocalDensity.current.weekDayWidth(constraints.maxWidth, days.size)
        Row(
            modifier = Modifier.fillMaxWidth().selectableGroup(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            days.forEach { day ->
                DayCell(
                    day = day,
                    isSelected = day.number == selectedDayNumber,
                    onClick = { onDaySelected(day.number) },
                    modifier = Modifier.width(cellWidth),
                )
            }
        }
    }
}

// Целые пиксели исключают переполнение последней ячейки из-за округления каждой ширины.
internal fun Density.weekDayWidth(
    stripWidthPx: Int,
    dayCount: Int,
): Dp = minOf(43.dp.roundToPx(), stripWidthPx / dayCount).toDp()

@Composable
private fun DayCell(
    day: CalendarDay,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier =
            modifier
                .heightIn(min = 62.dp)
                .clip(shape)
                .then(
                    if (isSelected) {
                        Modifier.background(brush = SelectedDayGradient)
                    } else {
                        Modifier.background(color = AppColors.BgDayCell)
                    },
                ).selectable(
                    selected = isSelected,
                    role = Role.Button,
                    onClick = onClick,
                ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = day.name,
                color = if (isSelected) Color.White else AppColors.TextMuted,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = day.number.toString(),
                color = if (isSelected) Color.White else AppColors.TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
internal fun SectionHeader(title: String) {
    Text(
        text = title,
        color = AppColors.TextPrimary,
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
    )
}

@Composable
internal fun WorkoutCard(workout: WorkoutItem) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 68.dp)
                .clip(shape)
                .background(color = AppColors.BgCard)
                .border(width = 1.dp, color = AppColors.BgCardBorder, shape = shape)
                .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = "${workout.time} — ${workout.duration}",
                    color = AppColors.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${workout.title} · ${workout.participant}",
                    color = AppColors.TextSecondary,
                    fontSize = 12.sp,
                )
            }
            WorkoutStatusPill(status = workout.status)
        }
    }
}

@Composable
private fun WorkoutStatusPill(status: WorkoutStatus) {
    val pillColor =
        when (status) {
            WorkoutStatus.Active -> AppColors.Green
            WorkoutStatus.Soon -> AppColors.Purple
        }
    val pillText =
        when (status) {
            WorkoutStatus.Active -> "Активно"
            WorkoutStatus.Soon -> "Скоро"
        }
    Box(
        modifier =
            Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(color = pillColor)
                .padding(horizontal = 10.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = pillText,
            color = Color.White,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}
