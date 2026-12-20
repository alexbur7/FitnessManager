package ru.alexbur.fintess_manager.presentation.main

import ru.alexbur.fintess_manager.common_presentation.session.ActiveRole

internal enum class BottomNavTab(
    val label: String,
) {
    Schedule("Расписание"),
    Clients("Клиенты"),
    Workouts("Тренировки"),
    Trainers("Тренеры"),
    Progress("Прогресс"),
    Profile("Профиль"),
    ;

    companion object {
        fun forRole(role: ActiveRole) =
            when (role) {
                ActiveRole.Trainer -> listOf(Schedule, Clients, Workouts, Profile)
                ActiveRole.Client -> listOf(Schedule, Trainers, Progress, Profile)
            }
    }
}
