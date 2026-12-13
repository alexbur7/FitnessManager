package ru.alexbur.fintess_manager.feature.clients.domain.interactor

import ru.alexbur.fintess_manager.common_presentation.local.FitnessStore
import ru.alexbur.fintess_manager.core.utils.safeRunCatching

internal class RelationshipsInteractor(private val store: FitnessStore) {
    val trainers = store.trainers
    val invitation = store.invitation

    fun renew() = safeRunCatching { store.renewInvitation() }
    fun find(code: String) = safeRunCatching { store.findTrainer(code) }
    fun connect(code: String) = safeRunCatching { store.connect(code) }
}
