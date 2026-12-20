package ru.alexbur.fintess_manager.data.account

import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import ru.alexbur.fintess_manager.common_presentation.session.ActiveRole
import ru.alexbur.fintess_manager.core.DispatcherProvider
import ru.alexbur.fintess_manager.domain.account.Account
import ru.alexbur.fintess_manager.domain.account.AccountChange
import ru.alexbur.fintess_manager.domain.account.AccountRepository

internal class AccountMapper {
    private fun role(value: String) =
        ActiveRole.entries.firstOrNull { it.name.equals(value, true) }
            ?: error("Неизвестная роль пользователя")

    fun map(dto: AccountResponse): Account {
        val available = dto.roles.map(::role).distinct()
        val active = dto.activeRole?.let(::role)
        require(available.isNotEmpty() && (active == null || active in available)) { "Роль недоступна" }
        return Account(
            dto.id,
            dto.fullName.trim(),
            dto.email,
            dto.birthDate?.let(LocalDate::parse),
            available,
            active,
            dto.notifications,
            TimeZone.of(dto.timeZone),
        )
    }

    fun patch(change: AccountChange) =
        when (change) {
            is AccountChange.SelectRole -> AccountPatch(role = change.role.name.lowercase())
            is AccountChange.PersonalData -> AccountPatch(fullName = change.fullName, birthDate = change.birthday?.toString())
            is AccountChange.Notifications -> AccountPatch(notifications = change.enabled)
        }
}

internal class AccountRepositoryImpl(
    private val api: AccountApi,
    private val mapper: AccountMapper,
    private val dispatchers: DispatcherProvider,
) : AccountRepository {
    override suspend fun load() = withContext(dispatchers.io()) { mapper.map(api.load()) }

    override suspend fun update(change: AccountChange) =
        withContext(dispatchers.io()) {
            mapper.map(api.update(mapper.patch(change)))
        }
}
