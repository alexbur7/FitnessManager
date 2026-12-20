package ru.alexbur.fintess_manager.presentation.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.todayIn
import ru.alexbur.fintess_manager.common_presentation.EventFlow
import ru.alexbur.fintess_manager.common_presentation.MutableEventFlow
import ru.alexbur.fintess_manager.common_presentation.error_handler.FitnessManagerErrorHandler
import ru.alexbur.fintess_manager.common_presentation.mvi.Navigation
import ru.alexbur.fintess_manager.common_presentation.mvi.ShowSnackBar
import ru.alexbur.fintess_manager.common_presentation.session.ActiveRole
import ru.alexbur.fintess_manager.domain.account.Account
import ru.alexbur.fintess_manager.domain.account.AccountChange
import ru.alexbur.fintess_manager.domain.account.AccountInteractor
import ru.alexbur.fintess_manager.presentation.main.navigation.MainRoute

internal class RoleViewModel(
    private val interactor: AccountInteractor,
    private val errors: FitnessManagerErrorHandler,
) : ViewModel() {
    val roles = interactor.account.roles
    private val selected = MutableStateFlow(roles.first())
    val selection = selected.asStateFlow()
    private val saving = MutableStateFlow(false)
    val busy = saving.asStateFlow()
    private val events = MutableEventFlow()
    val viewEvent: EventFlow = events

    fun select(role: ActiveRole) {
        if (!saving.value && role in roles) selected.value = role
    }

    fun confirm() {
        if (saving.value || interactor.role.value != null) return
        saving.value = true
        viewModelScope.launch {
            interactor
                .update(AccountChange.SelectRole(selected.value))
                .onSuccess { events.trySend(Navigation(MainRoute, RoleRoute)) }
                .onFailure {
                    saving.value = false
                    events.trySend(errors.handleError(it))
                }
        }
    }
}

internal data class ProfileState(
    val role: ActiveRole,
    val fullName: String,
    val birthday: LocalDate?,
    val notifications: Boolean,
    val email: String,
    val canChangeRole: Boolean,
    val editing: Boolean = false,
    val saving: Boolean = false,
    val error: String? = null,
) {
    private val parts =
        fullName
            .split(Regex("""\s+"""))
            .filter(String::isNotBlank)
            .take(2)
            .reversed()
    val name = parts.joinToString(" ").ifBlank { "Профиль" }
    val initials = parts.joinToString("") { it.take(1) }.ifBlank { email.take(1) }.uppercase()
}

internal fun parseBirthday(
    text: String,
    now: LocalDate,
): LocalDate? {
    if (!Regex("""\d{2}\.\d{2}\.\d{4}""").matches(text)) return null
    val (day, month, year) = text.split('.').map { it.toInt() }
    return runCatching { LocalDate(year, month, day) }
        .getOrNull()
        ?.takeIf { it.year >= 1900 && it <= now }
}

internal class ProfileViewModel(
    private val interactor: AccountInteractor,
    private val errors: FitnessManagerErrorHandler,
) : ViewModel() {
    private fun Account.toState() =
        ProfileState(
            requireNotNull(activeRole),
            fullName,
            birthday,
            notifications,
            email,
            roles.size > 1,
        )

    private val state = MutableStateFlow(interactor.account.toState())
    val viewState = state.asStateFlow()

    fun changeRole() {
        val role = interactor.account.roles.firstOrNull { it != state.value.role } ?: return
        update(AccountChange.SelectRole(role))
    }

    fun edit(open: Boolean) {
        if (!state.value.saving) state.value = state.value.copy(editing = open, error = null)
    }

    private fun update(change: AccountChange) {
        if (state.value.saving) return
        state.value = state.value.copy(saving = true, error = null)
        viewModelScope.launch {
            interactor
                .update(change)
                .onSuccess { state.value = it.toState() }
                .onFailure {
                    val message = (errors.handleError(it) as? ShowSnackBar)?.settings?.message
                    state.value = state.value.copy(saving = false, error = message ?: "Не удалось сохранить изменения")
                }
        }
    }

    fun setNotifications(enabled: Boolean) = update(AccountChange.Notifications(enabled))

    fun save(
        name: String,
        birthday: String,
    ) {
        if (state.value.saving) return
        val normalized = name.trim().replace(Regex("""\s+"""), " ")
        val date = parseBirthday(birthday.trim(), Clock.System.todayIn(interactor.account.timeZone))
        when {
            ' ' !in normalized || normalized.length > 100 -> {
                state.value = state.value.copy(error = "Укажите фамилию и имя")
            }

            birthday.isBlank() && state.value.birthday != null -> {
                state.value = state.value.copy(error = "Укажите дату рождения")
            }

            birthday.isNotBlank() && date == null -> {
                state.value = state.value.copy(error = "Введите дату в формате ДД.ММ.ГГГГ")
            }

            else -> {
                update(AccountChange.PersonalData(normalized, date))
            }
        }
    }
}
