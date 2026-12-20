package ru.alexbur.fintess_manager.feature.clients.domain.models

import kotlinx.datetime.LocalDate

internal data class Trainer(
    val relationshipId: String,
    val name: String,
    val totalWorkouts: Int,
)

internal data class TrainersPage(
    val trainers: List<Trainer>,
    val total: Int,
)

internal data class TrainerPreview(
    val name: String,
    val specialty: String,
    val experienceYears: Int,
)

internal data class Invitation(
    val code: String,
    val expiresOn: LocalDate,
)
