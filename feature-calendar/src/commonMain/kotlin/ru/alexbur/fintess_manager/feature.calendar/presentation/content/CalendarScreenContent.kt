package ru.alexbur.fintess_manager.feature.calendar.presentation.content

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Button
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.alexbur.fintess_manager.common_presentation.session.ActiveRole
import ru.alexbur.fintess_manager.feature.calendar.presentation.CalendarAction
import ru.alexbur.fintess_manager.feature.calendar.presentation.CalendarViewState
import ru.alexbur.fintess_manager.uikit.AppColors

@Composable
internal fun CalendarScreenContent(
    state: CalendarViewState,
    onAction: (CalendarAction) -> Unit,
    onPreviousWeek: () -> Unit,
    onNextWeek: () -> Unit,
    onRetry: () -> Unit,
) {
    val trainer = state.role == ActiveRole.Trainer
    Box(
        modifier = Modifier.fillMaxSize().background(AppColors.BgScreen),
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(Modifier.widthIn(max = 600.dp).fillMaxSize()) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding =
                    PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = 16.dp,
                        bottom = if (trainer) 90.dp else 20.dp,
                    ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    ScreenTitle(onPreviousWeek, onNextWeek)
                    state.role?.let { RoleBadge(it) }
                    Spacer(Modifier.height(10.dp))
                    WeekNavigation(
                        days = state.days,
                        selectedDayNumber = state.selectedDayNumber,
                        onDaySelected = { onAction(CalendarAction.DaySelected(it)) },
                    )
                }
                when {
                    state.isError -> {
                        item {
                            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Не удалось загрузить расписание", color = AppColors.TextPrimary)
                                Button(onClick = onRetry) { Text("Повторить") }
                            }
                        }
                    }

                    state.isLoading -> {
                        item {
                            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = AppColors.Purple)
                            }
                        }
                    }

                    else -> {
                        item { SectionHeader(state.sectionTitle) }
                        if (state.workouts.isEmpty()) {
                            item { Text("На этот день тренировок нет", color = AppColors.TextSecondary) }
                        }
                        items(state.workouts) { WorkoutCard(it) }
                    }
                }
            }
            if (trainer) {
                Box(
                    modifier =
                        Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 18.dp, bottom = 14.dp)
                            .size(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(SelectedDayGradient)
                            .clickable(role = Role.Button) { onAction(CalendarAction.CreateWorkout) }
                            .semantics { contentDescription = "Создать тренировку" },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("+", fontSize = 28.sp, color = Color.White)
                }
            }
        }
    }
}
