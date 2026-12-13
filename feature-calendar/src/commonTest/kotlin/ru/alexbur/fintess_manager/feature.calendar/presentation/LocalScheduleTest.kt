package ru.alexbur.fintess_manager.feature.calendar.presentation

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import ru.alexbur.fintess_manager.common_presentation.error_handler.FitnessManagerErrorHandler
import ru.alexbur.fintess_manager.common_presentation.local.ActiveRole
import ru.alexbur.fintess_manager.common_presentation.local.ClientOption
import ru.alexbur.fintess_manager.common_presentation.local.FitnessStore
import ru.alexbur.fintess_manager.common_presentation.local.Invitation
import ru.alexbur.fintess_manager.common_presentation.local.LocalWorkout
import ru.alexbur.fintess_manager.common_presentation.local.TrainerOption
import ru.alexbur.fintess_manager.common_presentation.mvi.Navigation
import ru.alexbur.fintess_manager.common_presentation.mvi.PopBackStack
import ru.alexbur.fintess_manager.feature.calendar.domain.interactor.LocalSchedule
import ru.alexbur.fintess_manager.feature.calendar.presentation.create.CreateAction
import ru.alexbur.fintess_manager.feature.calendar.presentation.create.CreateWorkoutViewModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class LocalScheduleTest {
    private val store = MemoryStore()
    private val selection = CalendarSelection()
    private val schedule = LocalSchedule(store)
    private val errorHandler = object : FitnessManagerErrorHandler {
        override fun handleError(error: Throwable): Nothing = throw error
    }

    private fun withCalendar(block: suspend TestScope.(CalendarViewModel) -> Unit) = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val model = CalendarViewModel(schedule, errorHandler, selection)
            selection.show(LocalDate.parse("2026-12-31"))
            runCurrent()
            block(model)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun roleAndRelationshipsControlVisibleParticipants() = withCalendar { model ->
        store.workouts.value = listOf(
            workout(1, "a", "2026-12-31", "Тренер А"),
            workout(2, "b", "2026-12-31", "Тренер Б"),
            workout(3, "c", "2026-12-31", "Тренер В"),
            workout(4, "a", "2026-05-31", "Другая неделя"),
        )
        runCurrent()
        assertEquals("Клиент", model.viewState.value.workouts.single().participant)
        store.selectRole(ActiveRole.Client)
        runCurrent()
        assertEquals(ActiveRole.Client, model.viewState.value.role)
        assertEquals(listOf("Тренер А", "Тренер Б"), model.viewState.value.workouts.map { it.participant })
        store.trainers.value = emptyList()
        runCurrent()
        assertTrue(model.viewState.value.workouts.isEmpty())
        assertTrue(schedule.create("a", listOf(LocalDate.parse("2026-12-31")), "10:00", "Кардио").isFailure)
    }

    @Test
    fun creationUsesFullDateAndRefreshesTheSelectedWeekOnlyOnce() = withCalendar { model ->
        model.obtainAction(CalendarAction.DaySelected(1))
        model.obtainAction(CalendarAction.CreateWorkout)
        val route = assertIs<Navigation>(model.viewEvent.first()).route
        assertEquals(CreateWorkoutRoute("2027-01-01"), route)
        val form = CreateWorkoutViewModel("2027-01-01", schedule, selection)
        form.obtainAction(CreateAction.PickClient("a"))
        form.obtainAction(CreateAction.Title(" Кардио "))
        form.obtainAction(CreateAction.Time("09:00"))
        form.obtainAction(CreateAction.ToggleDay(LocalDate.parse("2026-12-31")))
        form.obtainAction(CreateAction.ToggleDay(LocalDate.parse("2027-01-04")))
        repeat(2) { form.obtainAction(CreateAction.Save) }
        runCurrent()
        assertIs<PopBackStack>(form.viewEvent.first())
        assertEquals(1, store.calls)
        assertEquals(listOf("2026-12-31", "2027-01-01"), store.workouts.value.map { it.dateIso })
        assertEquals("Кардио", model.viewState.value.workouts.single().title)
        assertEquals("09:00", model.viewState.value.workouts.single().time)
        model.obtainAction(CalendarAction.DaySelected(31))
        assertEquals(1, model.viewState.value.workouts.size)
    }

    @Test
    fun validationConflictAndRetryKeepTheDraft() = withCalendar { model ->
        val form = CreateWorkoutViewModel("2026-12-31", schedule, selection)
        form.obtainAction(CreateAction.Save)
        assertNotNull(form.viewState.value.error)
        form.obtainAction(CreateAction.PickClient("a"))
        form.obtainAction(CreateAction.Title("   "))
        form.obtainAction(CreateAction.Save)
        assertNotNull(form.viewState.value.error)
        form.obtainAction(CreateAction.Title("Силовая"))
        form.obtainAction(CreateAction.Time("24:60"))
        form.obtainAction(CreateAction.Save)
        assertNotNull(form.viewState.value.error)
        assertEquals(0, store.calls)
        form.obtainAction(CreateAction.Date(LocalDate.parse("2027-03-09")))
        form.obtainAction(CreateAction.Time("1100"))
        store.conflict = true
        form.obtainAction(CreateAction.Save)
        runCurrent()
        assertFalse(form.viewState.value.submitted)
        assertEquals("Время занято", form.viewState.value.error)
        assertEquals("Силовая", form.viewState.value.title)
        assertEquals(31, model.viewState.value.selectedDayNumber)
        store.conflict = false
        form.obtainAction(CreateAction.Save)
        runCurrent()
        assertEquals(9, model.viewState.value.selectedDayNumber)
        assertEquals("Силовая", model.viewState.value.workouts.single().title)
    }

    private fun workout(id: Long, relationshipId: String, date: String, trainer: String) =
        LocalWorkout(id, relationshipId, date, "09:00", "10:00", "Кардио", "Клиент", trainer)

    private class MemoryStore : FitnessStore {
        override val role = MutableStateFlow<ActiveRole?>(ActiveRole.Trainer)
        override val clients = MutableStateFlow(listOf(ClientOption("a", "Клиент", 5)))
        override val trainers = MutableStateFlow(
            listOf(
                TrainerOption("a", "Тренер А", 5, 10, "2026-01-01"),
                TrainerOption("b", "Тренер Б", 3, 5, "2026-05-01"),
            ),
        )
        override val workouts = MutableStateFlow(emptyList<LocalWorkout>())
        var calls = 0
        var conflict = false
        override fun selectRole(role: ActiveRole) { this.role.value = role }

        override fun createWorkouts(relationshipId: String, datesIso: List<String>, startTime: String, title: String) {
            calls++
            require(!conflict) { "Время занято" }
            workouts.value += datesIso.mapIndexed { index, date ->
                LocalWorkout(index.toLong(), relationshipId, date, startTime, "10:00", title, "Клиент", "Тренер А")
            }
        }

        override val invitation = MutableStateFlow(Invitation("", ""))
        override fun renewInvitation() = error("Не используется")
        override fun findTrainer(code: String): String = error("Не используется")
        override fun connect(code: String) = error("Не используется")
    }
}
