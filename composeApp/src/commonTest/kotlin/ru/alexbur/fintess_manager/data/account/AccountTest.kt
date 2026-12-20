package ru.alexbur.fintess_manager.data.account

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.koin.core.qualifier.named
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import ru.alexbur.fintess_manager.common_presentation.di.presentationModule
import ru.alexbur.fintess_manager.common_presentation.mediators.PreferenceMediator
import ru.alexbur.fintess_manager.common_presentation.mvi.Navigation
import ru.alexbur.fintess_manager.common_presentation.session.ActiveRole
import ru.alexbur.fintess_manager.common_presentation.session.RoleProvider
import ru.alexbur.fintess_manager.core.di.baseModule
import ru.alexbur.fintess_manager.di.FitnessApiMode
import ru.alexbur.fintess_manager.di.appModule
import ru.alexbur.fintess_manager.di.fitnessTransport
import ru.alexbur.fintess_manager.di.requireHttpsEndpoint
import ru.alexbur.fintess_manager.domain.account.AccountChange
import ru.alexbur.fintess_manager.domain.account.AccountInteractor
import ru.alexbur.fintess_manager.feature.login.presentation.navigation.LoginRoute
import ru.alexbur.fintess_manager.network.di.apiModule
import ru.alexbur.fintess_manager.network.domain.ErrorModel
import ru.alexbur.fintess_manager.presentation.account.ProfileViewModel
import ru.alexbur.fintess_manager.presentation.account.RoleRoute
import ru.alexbur.fintess_manager.presentation.account.RoleViewModel
import ru.alexbur.fintess_manager.presentation.account.parseBirthday
import ru.alexbur.fintess_manager.presentation.app.AppViewModel
import ru.alexbur.fintess_manager.presentation.app.StartupState
import ru.alexbur.fintess_manager.presentation.main.BottomNavTab
import ru.alexbur.fintess_manager.presentation.main.navigation.MainRoute
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AccountTest {
    @Test
    fun startupRoleAndProfileUseTheSameApiAndPublishOnlyConfirmedChanges() =
        runTest {
            Dispatchers.setMain(StandardTestDispatcher(testScheduler))
            val app =
                koinApplication {
                    modules(
                        apiModule,
                        baseModule,
                        presentationModule(),
                        appModule,
                        fitnessTransport(FitnessApiMode.Mock, null, persistentMock = false),
                        module { single<PreferenceMediator> { TestPreferences() } },
                    )
                }
            try {
                val koin = app.koin
                val model = koin.get<AppViewModel>()
                val startup = model.startup
                assertEquals(StartupState.Ready(LoginRoute), startup.value)
                val preferences = koin.get<PreferenceMediator>()
                val http = koin.get<HttpClient>(named("fitness"))
                val challenge =
                    http
                        .post("login/get-otp") {
                            contentType(ContentType.Application.Json)
                            setBody(buildJsonObject { put("email", "new@example.com") })
                        }.body<JsonObject>()
                        .getValue("challenge_id")
                        .jsonPrimitive.content
                val auth =
                    http
                        .post("login/send-otp") {
                            contentType(ContentType.Application.Json)
                            setBody(
                                buildJsonObject {
                                    put("challenge_id", challenge)
                                    put("otp", "012345")
                                },
                            )
                        }.body<JsonObject>()
                preferences.saveTokens(
                    auth.getValue("access_token").jsonPrimitive.content,
                    auth.getValue("refresh_token").jsonPrimitive.content,
                )
                model.signedIn()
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
                assertNull(before.birthday)
                assertEquals("new@example.com", before.email)
                val change = AccountChange.PersonalData("Некорректно", before.birthday)
                assertIs<ErrorModel>(interactor.update(change).exceptionOrNull())
                assertEquals(before, interactor.account)
                val profile = koin.get<ProfileViewModel>()
                profile.edit(true)
                profile.save("Орлов Юрий", "29.02.2025")
                assertTrue(profile.viewState.value.editing)
                assertNotNull(profile.viewState.value.error)
                profile.save("Орлов Юрий", " ")
                assertNull(profile.viewState.first { !it.saving }.birthday)
                assertNull(profile.viewState.value.error)

                profile.edit(true)
                profile.save(" Орлов   Юрий ", "29.02.2000")
                val updated = profile.viewState.first { !it.saving }
                assertFalse(updated.editing)
                assertEquals("Юрий Орлов", updated.name)
                profile.edit(true)
                profile.save("Иванов Иван", " ")
                assertEquals("Укажите дату рождения", profile.viewState.value.error)
                assertTrue(profile.viewState.value.editing)
                assertFalse(profile.viewState.value.saving)
                profile.edit(false)
                profile.setNotifications(false)
                assertFalse(profile.viewState.first { !it.saving }.notifications)
                val actual = interactor.load().getOrThrow()
                assertEquals("Орлов Юрий", actual.fullName)
                assertEquals(LocalDate(2000, 2, 29), actual.birthday)
                assertEquals(before.email, actual.email)
                assertFalse(actual.notifications)
                val refreshToken = preferences.refreshToken
                preferences.saveTokens("expired", refreshToken)
                assertEquals(
                    StartupState.Ready(MainRoute),
                    koin.get<AppViewModel>().startup.first { it != StartupState.Loading },
                )
                assertNotEquals("expired", preferences.accessToken)
                assertEquals(refreshToken, preferences.refreshToken)

                preferences.saveTokens("expired-again", "invalid")
                assertEquals(
                    StartupState.Ready(LoginRoute),
                    koin.get<AppViewModel>().startup.first { it != StartupState.Loading },
                )
                assertEquals("", preferences.accessToken)
                assertEquals("", preferences.refreshToken)
            } finally {
                app.koin.get<HttpClient>(named("fitness")).close()
                app.close()
                Dispatchers.resetMain()
            }
        }

    @Test
    fun serverRequiresAnExplicitHttpsEndpoint() {
        assertEquals("https://fitness.example.com/api/", requireHttpsEndpoint("https://fitness.example.com/api"))
        assertFailsWith<IllegalArgumentException> { requireHttpsEndpoint(null) }
        assertFailsWith<IllegalArgumentException> { requireHttpsEndpoint("http://fitness.example.com/") }
        assertFailsWith<IllegalArgumentException> { requireHttpsEndpoint("https://user@fitness.example.com/") }
        assertFailsWith<IllegalArgumentException> { requireHttpsEndpoint("https://fitness.example.com/?key=value") }
    }

    @Test
    fun birthdayAndTabsDependOnDateAndRole() {
        val day = LocalDate(2026, 12, 13)
        assertNull(parseBirthday("29.02.2025", day))
        assertEquals(LocalDate(2000, 2, 29), parseBirthday("29.02.2000", day))
        assertNull(parseBirthday("14.12.2026", day))
        assertEquals(
            listOf("Расписание", "Тренеры", "Прогресс", "Профиль"),
            BottomNavTab.forRole(ActiveRole.Client).map { it.label },
        )
        assertEquals(
            listOf("Расписание", "Клиенты", "Тренировки", "Профиль"),
            BottomNavTab.forRole(ActiveRole.Trainer).map { it.label },
        )
    }
}

private class TestPreferences : PreferenceMediator {
    override val installationId = "test-installation"
    override var accessToken = ""
    override var refreshToken = ""

    override fun saveTokens(
        accessToken: String,
        refreshToken: String,
    ) {
        this.accessToken = accessToken
        this.refreshToken = refreshToken
    }
}
