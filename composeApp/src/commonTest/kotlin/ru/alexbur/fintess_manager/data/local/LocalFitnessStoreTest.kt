package ru.alexbur.fintess_manager.data.local

import kotlinx.datetime.LocalDate
import ru.alexbur.fintess_manager.common_presentation.local.ActiveRole
import ru.alexbur.fintess_manager.presentation.account.RoleRoute
import ru.alexbur.fintess_manager.presentation.account.parseBirthday
import ru.alexbur.fintess_manager.presentation.app.AppViewModel
import ru.alexbur.fintess_manager.presentation.main.BottomNavTab
import ru.alexbur.fintess_manager.presentation.main.navigation.MainRoute
import kotlin.test.*

class LocalFitnessStoreTest {
    private var day = LocalDate(2026, 12, 13)
    private var saved: String? = null
    private fun store() = LocalFitnessStore(saved, { saved = it }, { day })

    @Test
    fun firstSelectionAndRoleSpecificTabs() {
        val store = store()
        assertEquals(RoleRoute, AppViewModel(store).startDestination)
        store.selectRole(ActiveRole.Client)
        assertEquals(MainRoute, AppViewModel(store()).startDestination)
        assertEquals(ActiveRole.Client, store().role.value)
        assertEquals(listOf("Расписание", "Тренеры", "Прогресс", "Профиль"),
            BottomNavTab.forRole(ActiveRole.Client).map { it.label })
        store.selectRole(ActiveRole.Trainer)
        assertEquals(ActiveRole.Trainer, store().role.value)
        assertEquals(listOf("Расписание", "Клиенты", "Тренировки", "Профиль"),
            BottomNavTab.forRole(ActiveRole.Trainer).map { it.label })
    }

    @Test
    fun connectedParticipantsSeeSameWorkoutAfterRestart() {
        val store = store()
        val code = store.invitation.value.code
        store.selectRole(ActiveRole.Client)
        val trainer = store.findTrainer(code.lowercase())
        store.connect(code)
        val pair = store.clients.value.last().relationshipId
        assertEquals(pair, store.trainers.value.single { it.name == trainer }.relationshipId)
        assertFailsWith<IllegalArgumentException> { store.connect(code) }
        assertFailsWith<IllegalArgumentException> { store.createWorkouts(pair, listOf(day.toString()), "17:15", "Зал") }
        store.selectRole(ActiveRole.Trainer)
        store.createWorkouts(pair, listOf(day.toString(), day.toString()), "17:15", "Зал")
        val item = store().workouts.value.single { it.relationshipId == pair }
        assertEquals("18:15", item.endTime)
        assertEquals(trainer, item.trainerName)
    }

    @Test
    fun conflictingBatchDoesNotSavePartialResults() {
        val store = store()
        store.selectRole(ActiveRole.Trainer)
        val before = saved
        assertFailsWith<IllegalArgumentException> {
            store.createWorkouts("c2", listOf("2026-12-12", day.toString()), "08:30", "Бег")
        }
        assertEquals(before, saved)
        store.createWorkouts("c2", listOf(day.toString()), "09:00", "Бег")
        assertTrue(store().workouts.value.any { it.title == "Бег" && it.endTime == "10:00" })
    }

    @Test
    fun replacedAndExpiredInvitationsAreRejected() {
        val store = store()
        val old = store.invitation.value.code
        store.renewInvitation()
        val current = store.invitation.value
        assertFailsWith<IllegalArgumentException> { store.findTrainer(old) }
        day = LocalDate(2026, 12, 19)
        assertEquals(day.toString(), current.expiresIso)
        assertTrue(store.findTrainer(current.code).isNotBlank())
        day = LocalDate(2026, 12, 20)
        assertFailsWith<IllegalArgumentException> { store.connect(current.code) }
    }

    @Test
    fun connectedProfilesAndBusySlotsAreSharedByBothRoles() {
        val store = store()
        store.selectRole(ActiveRole.Client)
        store.connect(store.invitation.value.code)
        val pair = store.clients.value.last().relationshipId
        store.selectRole(ActiveRole.Trainer)
        assertFailsWith<IllegalArgumentException> {
            store.createWorkouts(pair, listOf(day.toString()), "16:30", "Кардио")
        }
        store.createWorkouts(pair, listOf(day.toString()), "17:00", "Кардио")
        store.updateProfile(ActiveRole.Trainer, LocalProfile("Смирнова Ольга"))
        store.updateProfile(ActiveRole.Client, LocalProfile("Орлов Юрий"))
        val restored = store()
        assertEquals("Ольга Смирнова", restored.trainers.value.last().name)
        assertEquals("Юрий Орлов", restored.clients.value.last().name)
        val lesson = restored.workouts.value.single { it.relationshipId == pair }
        assertEquals("Ольга Смирнова", lesson.trainerName)
        assertEquals("Юрий Орлов", lesson.clientName)
    }

    @Test
    fun birthdayMustExistAndNotBeInTheFuture() {
        assertNull(parseBirthday("29.02.2025", day))
        assertEquals(LocalDate(2000, 2, 29), parseBirthday("29.02.2000", day))
        assertNull(parseBirthday("14.12.2026", day))
    }
}
