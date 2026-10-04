package ru.alexbur.fintess_manager.common_presentation.utils

import ru.alexbur.fintess_manager.common_presentation.AvatarGradient
import kotlin.math.abs

// Сервер не отдаёт avatarGradient (чисто визуальный enum) — вычисляем детерминированно из
// relationshipId, чтобы одному и тому же клиенту всегда соответствовал один и тот же градиент.
fun computeAvatarGradient(relationshipId: String): AvatarGradient =
    AvatarGradient.entries[abs(relationshipId.hashCode()) % AvatarGradient.entries.size]
