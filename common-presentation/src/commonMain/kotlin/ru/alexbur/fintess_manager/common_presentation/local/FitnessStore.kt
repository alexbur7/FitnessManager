package ru.alexbur.fintess_manager.common_presentation.local

import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.Serializable

enum class ActiveRole { Trainer, Client }

@Serializable
data class ClientOption(
    val relationshipId: String,
    val name: String,
    val remainingWorkouts: Int,
    val sinceIso: String? = null,
    val birthdayIso: String? = null,
)

fun interface CurrentWeight {
    suspend fun kilograms(): Double?
}

@Serializable
data class TrainerOption(val relationshipId: String, val name: String, val remainingWorkouts: Int, val totalWorkouts: Int, val sinceIso: String)

@Serializable
data class LocalWorkout(
    val id: Long,
    val relationshipId: String,
    val dateIso: String,
    val startTime: String,
    val endTime: String,
    val title: String,
    val clientName: String,
    val trainerName: String,
    val active: Boolean = false,
)

interface FitnessStore {
    val role: StateFlow<ActiveRole?>
    fun selectRole(role: ActiveRole)
    val clients: StateFlow<List<ClientOption>>
    val trainers: StateFlow<List<TrainerOption>>
    val workouts: StateFlow<List<LocalWorkout>>
    fun createWorkouts(relationshipId: String, datesIso: List<String>, startTime: String, title: String)
    val invitation: StateFlow<Invitation>
    fun renewInvitation()
    fun findTrainer(code: String): String
    fun connect(code: String)
}

@Serializable
data class Invitation(val code: String, val expiresIso: String)
