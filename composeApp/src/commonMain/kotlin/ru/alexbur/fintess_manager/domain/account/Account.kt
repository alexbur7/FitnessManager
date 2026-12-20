package ru.alexbur.fintess_manager.domain.account

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import ru.alexbur.fintess_manager.common_presentation.session.ActiveRole
import ru.alexbur.fintess_manager.common_presentation.session.RoleProvider
import ru.alexbur.fintess_manager.core.utils.safeRunCatching

internal data class Account(
    val id: String,
    val fullName: String,
    val email: String,
    val birthday: LocalDate?,
    val roles: List<ActiveRole>,
    val activeRole: ActiveRole?,
    val notifications: Boolean,
    val timeZone: TimeZone,
)

internal sealed interface AccountChange {
    data class SelectRole(
        val role: ActiveRole,
    ) : AccountChange

    data class PersonalData(
        val fullName: String,
        val birthday: LocalDate?,
    ) : AccountChange

    data class Notifications(
        val enabled: Boolean,
    ) : AccountChange
}

internal interface AccountRepository {
    suspend fun load(): Account

    suspend fun update(change: AccountChange): Account
}

// Publish a role only after the backend has accepted the change.
internal class AccountInteractor(
    private val repository: AccountRepository,
) : RoleProvider {
    private val currentRole = MutableStateFlow<ActiveRole?>(null)
    override val role = currentRole.asStateFlow()
    override val timeZone: String get() = account.timeZone.id
    lateinit var account: Account
        private set

    suspend fun load() = safeRunCatching { publish(repository.load()) }

    suspend fun update(change: AccountChange) =
        safeRunCatching {
            if (change is AccountChange.SelectRole) require(change.role in account.roles) { "Роль недоступна" }
            val updated = repository.update(change)
            if (change is AccountChange.SelectRole) {
                require(updated.activeRole == change.role) { "Сервер не подтвердил смену роли" }
            }
            publish(updated)
        }

    private fun publish(profile: Account): Account {
        account = profile
        currentRole.value = profile.activeRole
        return profile
    }
}
