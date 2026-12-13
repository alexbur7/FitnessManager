package ru.alexbur.fintess_manager.common_presentation.session

import kotlinx.coroutines.flow.StateFlow

enum class ActiveRole { Trainer, Client }

interface RoleProvider {
    val role: StateFlow<ActiveRole?>
    val timeZone: String
}
