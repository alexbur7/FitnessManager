package ru.alexbur.fintess_manager.feature.clients.domain.models

import kotlinx.datetime.LocalDate

internal data class ClientDetail(
    val relationshipsId: String,
    override val name: String,
    override val remainingWorkouts: Int,
    override val workoutsStatus: String?,
    val weightKg: Double,
    val heightCm: Int,
    val age: Int,
    override val clientSince: LocalDate,
) : RelationshipDetail

internal sealed interface RelationshipDetail {
    val name: String
    val remainingWorkouts: Int
    val workoutsStatus: String?
    val clientSince: LocalDate
}

internal data class TrainerDetail(
    override val name: String,
    override val remainingWorkouts: Int,
    override val workoutsStatus: String?,
    override val clientSince: LocalDate,
    val totalWorkouts: Int,
) : RelationshipDetail
