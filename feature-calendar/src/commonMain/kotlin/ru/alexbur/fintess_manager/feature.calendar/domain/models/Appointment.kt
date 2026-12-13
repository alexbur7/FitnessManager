package ru.alexbur.fintess_manager.feature.calendar.domain.models

import kotlinx.datetime.LocalDate

internal data class Appointment(
    val id: Long,
    val relationshipId: String,
    val date: LocalDate,
    val time: String,
    val endTime: String,
    val title: String,
    val clientName: String,
    val status: Status,
    val trainerName: String,
) {
    enum class Status {
        ACTIVE,
        SOON;

        companion object {
            fun create(value: String): Status {
                return entries.find { it.name.equals(value, true) } ?: SOON
            }
        }
    }
}
