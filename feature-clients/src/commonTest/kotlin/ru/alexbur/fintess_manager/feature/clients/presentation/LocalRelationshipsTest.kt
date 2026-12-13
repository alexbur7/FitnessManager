package ru.alexbur.fintess_manager.feature.clients.presentation

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.Clock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import ru.alexbur.fintess_manager.common_presentation.error_handler.FitnessManagerErrorHandler
import ru.alexbur.fintess_manager.common_presentation.local.ActiveRole
import ru.alexbur.fintess_manager.common_presentation.local.ClientOption
import ru.alexbur.fintess_manager.common_presentation.local.FitnessStore
import ru.alexbur.fintess_manager.common_presentation.local.Invitation
import ru.alexbur.fintess_manager.common_presentation.local.LocalWorkout
import ru.alexbur.fintess_manager.common_presentation.local.TrainerOption
import ru.alexbur.fintess_manager.common_presentation.mvi.ShowSnackBar
import ru.alexbur.fintess_manager.feature.clients.data.repository.LocalClientsRepository
import ru.alexbur.fintess_manager.feature.clients.data.repository.LocalTrainingsRepository
import ru.alexbur.fintess_manager.feature.clients.domain.interactor.RelationshipsInteractor
import ru.alexbur.fintess_manager.feature.clients.domain.models.TrainerDetail
import ru.alexbur.fintess_manager.feature.clients.presentation.detail.formatTogether
import ru.alexbur.fintess_manager.feature.clients.presentation.invitation.InvitationState
import ru.alexbur.fintess_manager.feature.clients.presentation.invitation.InvitationViewModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LocalRelationshipsTest {
    private val store = FakeStore()
    private val invitation = InvitationViewModel(
        RelationshipsInteractor(store),
        object : FitnessManagerErrorHandler {
            override fun handleError(error: Throwable) = ShowSnackBar(error.message.orEmpty())
        },
    )

    @Test
    fun `search filters before pagination and keeps relationship identifiers`() = runTest {
        val repository = LocalClientsRepository(store)
        val page = repository.getClients(limit = 1, offset = 1, query = " ПЕТРОВ ")
        assertEquals(2, page.total)
        assertEquals("third", page.clients.single().relationshipsId)
    }

    @Test
    fun `trainer gets only their own appointments sorted by time on selected date`() = runTest {
        val repository = LocalTrainingsRepository(store, trainerProfile = true)
        val detail = assertIs<TrainerDetail>(repository.getClientDetail("trainer"))
        assertEquals(42, detail.totalWorkouts)
        assertEquals(listOf(3L, 1L), repository.getClientTrainings("trainer", "2026-03-01").map { it.id })
        assertTrue(repository.getClientTrainings("trainer", "2026-03-03").isEmpty())
    }

    @Test
    fun `trainer tenure uses whole years or months`() {
        val first = LocalDate(2024, 3, 1)
        assertEquals("2 года", formatTogether(first, LocalDate(2026, 3, 1)))
        assertEquals("11 месяцев", formatTogether(first, LocalDate(2025, 2, 28)))
    }

    @Test
    fun `invitation includes last day and can be replaced`() {
        invitation.showInvite()
        val original = assertIs<InvitationState.Invite>(invitation.viewState.value)
        assertEquals("Действителен 7 дней", original.validity)
        assertFalse(original.expired)
        invitation.renew()
        assertTrue(assertIs<InvitationState.Invite>(invitation.viewState.value).expired)
    }

    @Test
    fun `editing a verified code invalidates it and confirmation is explicit and single`() {
        invitation.showConnect()
        invitation.edit(" ip-7x4k ")
        assertEquals("Тренер", assertIs<InvitationState.Connect>(invitation.viewState.value).trainer)
        invitation.edit("IP-7X4")
        assertNull(assertIs<InvitationState.Connect>(invitation.viewState.value).trainer)
        invitation.confirm()
        invitation.edit("IP-XXXX")
        assertEquals("Неверный код", assertIs<InvitationState.Connect>(invitation.viewState.value).error)
        invitation.confirm()
        assertEquals(0, store.confirmations)
        invitation.edit("IP-7X4K")
        invitation.confirm()
        invitation.confirm()
        assertEquals(1, store.confirmations)
        assertEquals(InvitationState.Hidden, invitation.viewState.value)
    }

    private class FakeStore : FitnessStore {
        override val role = MutableStateFlow<ActiveRole?>(ActiveRole.Trainer)
        override val clients = MutableStateFlow(
            listOf(ClientOption("first", "Иван Петров", 4), ClientOption("other", "Олег Смирнов", 3),
                ClientOption("third", "Анна Петрова", 2)),
        )
        override val trainers = MutableStateFlow(listOf(TrainerOption("trainer", "Тренер", 4, 42, "2024-03-01")))
        override val workouts = MutableStateFlow(
            listOf(
                LocalWorkout(1, "trainer", "2026-03-01", "12:00", "13:00", "Бег", "Иван", "Тренер"),
                LocalWorkout(2, "other", "2026-03-01", "10:00", "11:00", "Бег", "Олег", "Пётр"),
                LocalWorkout(3, "trainer", "2026-03-01", "08:00", "09:00", "Бег", "Иван", "Тренер"),
                LocalWorkout(4, "trainer", "2026-03-02", "09:00", "10:00", "Бег", "Иван", "Тренер"),
            ),
        )
        private val today = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
        override val invitation = MutableStateFlow(Invitation("IP-7X4K", today.plus(6, DateTimeUnit.DAY).toString()))
        var confirmations = 0

        override fun selectRole(role: ActiveRole) = error("unused")
        override fun createWorkouts(relationshipId: String, datesIso: List<String>, startTime: String, title: String) =
            error("unused")
        override fun renewInvitation() {
            invitation.value = Invitation("IP-ABCD", "2020-01-01")
        }

        override fun findTrainer(code: String): String {
            require(invitation.value.code == code) { "Неверный код" }
            return "Тренер"
        }

        override fun connect(code: String) {
            findTrainer(code)
            confirmations++
        }
    }
}
