package ru.alexbur.fintess_manager.feature.calendar.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import kotlinx.datetime.LocalDate
import ru.alexbur.fintess_manager.common_presentation.session.ActiveRole
import ru.alexbur.fintess_manager.feature.calendar.domain.models.ClientOption
import ru.alexbur.fintess_manager.feature.calendar.presentation.content.CalendarScreenContent
import ru.alexbur.fintess_manager.feature.calendar.presentation.create.CreateWorkoutScreenContent
import ru.alexbur.fintess_manager.feature.calendar.presentation.create.CreateWorkoutState

@Composable
@Preview(widthDp = 375, heightDp = 688)
private fun TrainerPreview() = SchedulePreview(ActiveRole.Trainer)

@Composable
@Preview(widthDp = 320, heightDp = 580)
private fun ClientPreview() = SchedulePreview(ActiveRole.Client)

@Composable
private fun SchedulePreview(role: ActiveRole) {
    val state =
        CalendarViewState(
            days = weekDays.mapIndexed { index, name -> CalendarDay(name, index + 23, index == 3) },
            selectedDayNumber = 26,
            role = role,
            sectionTitle = "Сегодня — 1 тренировка",
            workouts = listOf(WorkoutItem("11:30", "12:30", "Кардио + растяжка", "Алексей Смирнов", WorkoutStatus.Soon)),
        )
    CalendarScreenContent(state, {}, {}, {}, {})
}

@Composable
@Preview(widthDp = 375, heightDp = 812)
private fun FormPreview() {
    val state =
        CreateWorkoutState(
            date = LocalDate(2026, 6, 26),
            client = ClientOption("1", "Мария Козлова", 5),
            title = "Кардио + растяжка",
            time = "1130",
        )
    CreateWorkoutScreenContent(state, {}, {})
}
