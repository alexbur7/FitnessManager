package ru.alexbur.fintess_manager.presentation.account

import androidx.lifecycle.ViewModel
import ru.alexbur.fintess_manager.data.local.LocalFitnessStore
import ru.alexbur.fintess_manager.data.local.LocalProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.datetime.LocalDate
import ru.alexbur.fintess_manager.common_presentation.EventFlow
import ru.alexbur.fintess_manager.common_presentation.MutableEventFlow
import ru.alexbur.fintess_manager.common_presentation.local.ActiveRole
import ru.alexbur.fintess_manager.common_presentation.local.FitnessStore
import ru.alexbur.fintess_manager.common_presentation.mvi.Navigation
import ru.alexbur.fintess_manager.data.local.today
import ru.alexbur.fintess_manager.presentation.main.navigation.MainRoute

internal class RoleViewModel(private val store: FitnessStore) : ViewModel() {
    private val selected = MutableStateFlow(ActiveRole.Trainer)
    val selection = selected.asStateFlow()
    private val events = MutableEventFlow()
    val viewEvent: EventFlow = events

    fun select(role: ActiveRole) { selected.value = role }

    fun confirm() {
        if (store.role.value != null) return
        store.selectRole(selected.value)
        events.trySend(Navigation(MainRoute, RoleRoute))
    }
}

internal data class ProfileState(
    val role: ActiveRole,
    val fullName: String,
    val birthday: LocalDate,
    val notifications: Boolean,
) {
    private val parts = fullName.split(" ")
    val name = listOf(parts[1], parts[0]).joinToString(" ")
    val initials = "${parts[1].first()}${parts[0].first()}".uppercase()
}

internal fun parseBirthday(text: String, now: LocalDate): LocalDate? {
    if (!Regex("""\d{2}\.\d{2}\.\d{4}""").matches(text)) return null
    val (day, month, year) = text.split('.').map { it.toInt() }
    return runCatching { LocalDate(year, month, day) }.getOrNull()
        ?.takeIf { it.year >= 1900 && it <= now }
}

internal class ProfileViewModel(private val store: LocalFitnessStore) : ViewModel() {
    private val role = requireNotNull(store.role.value)
    private fun LocalProfile.toState() = ProfileState(role, fullName, birthday, notifications)
    private val state = MutableStateFlow(store.profile(role).toState())
    val viewState = state.asStateFlow()

    fun changeRole() {
        store.selectRole(if (role == ActiveRole.Trainer) ActiveRole.Client else ActiveRole.Trainer)
    }

    private fun update(profile: LocalProfile) {
        store.updateProfile(role, profile)
        state.value = profile.toState()
    }

    fun setNotifications(enabled: Boolean) {
        update(store.profile(role).copy(notifications = enabled))
    }

    fun save(name: String, birthday: String): String? {
        val normalized = name.trim().replace(Regex("""\s+"""), " ")
        if (' ' !in normalized || normalized.length > 100) return "Укажите фамилию и имя"
        val date = parseBirthday(birthday, today()) ?: return "Введите дату в формате ДД.ММ.ГГГГ"
        update(store.profile(role).copy(fullName = normalized, birthday = date))
        return null
    }
}
