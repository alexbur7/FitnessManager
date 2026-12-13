package ru.alexbur.fintess_manager.feature.calendar.domain.models

import kotlinx.datetime.LocalDate

internal data class WorkoutDraft(
    val relationshipId: String,
    val dates: List<LocalDate>,
    val startTime: String,
    val title: String,
    val timeZone: String,
    val durationMinutes: Int = 60,
)

internal data class CreatedWorkouts(
    val appointmentIds: List<Long>,
    val relationshipId: String,
    val dates: List<LocalDate>,
)
