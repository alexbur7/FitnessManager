package ru.alexbur.fintess_manager.data.account

import io.ktor.client.HttpClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.*
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import org.koin.core.qualifier.named
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import ru.alexbur.fintess_manager.common_presentation.di.presentationModule
import ru.alexbur.fintess_manager.common_presentation.mvi.Navigation
import ru.alexbur.fintess_manager.common_presentation.session.ActiveRole
import ru.alexbur.fintess_manager.common_presentation.session.RoleProvider
import ru.alexbur.fintess_manager.core.di.baseModule
import ru.alexbur.fintess_manager.di.FitnessApiMode
import ru.alexbur.fintess_manager.di.appModule
import ru.alexbur.fintess_manager.di.fitnessTransport
import ru.alexbur.fintess_manager.domain.account.AccountChange
import ru.alexbur.fintess_manager.domain.account.AccountInteractor
import ru.alexbur.fintess_manager.mock_api.mockApiClient
import ru.alexbur.fintess_manager.network.di.apiModule
import ru.alexbur.fintess_manager.network.domain.ErrorModel
import ru.alexbur.fintess_manager.presentation.account.*
import ru.alexbur.fintess_manager.presentation.app.AppViewModel
import ru.alexbur.fintess_manager.presentation.app.StartupState
import ru.alexbur.fintess_manager.presentation.main.BottomNavTab
import ru.alexbur.fintess_manager.presentation.main.navigation.MainRoute
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class AccountTest {
    @Test
    fun startupRoleAndProfileUseTheSameApiAndPublishOnlyConfirmedChanges() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val app = koinApplication {
            modules(apiModule, baseModule, presentationModule, appModule, module {
                single<HttpClient>(named("fitness")) { mockApiClient(get<Json>(), persistent = false) }
            })
        }
        try {
            val koin = app.koin
            val startup = koin.get<AppViewModel>().startup
            assertEquals(StartupState.Ready(RoleRoute), startup.first { it != StartupState.Loading })
            val role = koin.get<RoleProvider>().role
            val selection = koin.get<RoleViewModel>()
            selection.select(ActiveRole.Client)
            selection.confirm()
            selection.confirm()
            assertTrue(selection.busy.value)
            assertNull(role.value)
            assertEquals(MainRoute, assertIs<Navigation>(selection.viewEvent.first()).route)
            assertEquals(ActiveRole.Client, role.value)
            val interactor = koin.get<AccountInteractor>()
            val before = interactor.account
            val change = AccountChange.PersonalData("Некорректно", before.birthday)
            assertIs<ErrorModel>(interactor.update(change).exceptionOrNull())
            assertEquals(before, interactor.account)
            val profile = koin.get<ProfileViewModel>()
            profile.edit(true)
            profile.save("Орлов Юрий", "29.02.2025")
            assertTrue(profile.viewState.value.editing)
            assertNotNull(profile.viewState.value.error)
            profile.save(" Орлов   Юрий ", "29.02.2000")
            val updated = profile.viewState.first { !it.saving }
            assertFalse(updated.editing)
            assertEquals("Юрий Орлов", updated.name)
            profile.setNotifications(false)
            assertFalse(profile.viewState.first { !it.saving }.notifications)
            val actual = interactor.load().getOrThrow()
            assertEquals("Орлов Юрий", actual.fullName)
            assertEquals(LocalDate(2000, 2, 29), actual.birthday)
            assertEquals(before.phone, actual.phone)
            assertFalse(actual.notifications)
            assertEquals(StartupState.Ready(MainRoute),
                koin.get<AppViewModel>().startup.first { it != StartupState.Loading })
        } finally {
            app.koin.get<HttpClient>(named("fitness")).close()
            app.close()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun serverModeResolvesTheUnqualifiedNetworkClient() {
        val app = koinApplication {
            modules(fitnessTransport(FitnessApiMode.Server), module {
                single<HttpClient> { mockApiClient(Json, persistent = false) }
            })
        }
        try {
            assertSame(app.koin.get<HttpClient>(), app.koin.get<HttpClient>(named("fitness")))
        } finally {
            app.koin.get<HttpClient>().close()
            app.close()
        }
    }

    @Test
    fun birthdayAndTabsDependOnDateAndRole() {
        val day = LocalDate(2026, 12, 13)
        assertNull(parseBirthday("29.02.2025", day))
        assertEquals(LocalDate(2000, 2, 29), parseBirthday("29.02.2000", day))
        assertNull(parseBirthday("14.12.2026", day))
        assertEquals(listOf("Расписание", "Тренеры", "Прогресс", "Профиль"),
            BottomNavTab.forRole(ActiveRole.Client).map { it.label })
        assertEquals(listOf("Расписание", "Клиенты", "Тренировки", "Профиль"),
            BottomNavTab.forRole(ActiveRole.Trainer).map { it.label })
    }
}
