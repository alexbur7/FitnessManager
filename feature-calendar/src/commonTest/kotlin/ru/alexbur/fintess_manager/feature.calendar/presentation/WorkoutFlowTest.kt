package ru.alexbur.fintess_manager.feature.calendar.presentation

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import ru.alexbur.fintess_manager.common_presentation.error_handler.FitnessManagerErrorHandler
import ru.alexbur.fintess_manager.common_presentation.mvi.Navigation
import ru.alexbur.fintess_manager.common_presentation.mvi.PopBackStack
import ru.alexbur.fintess_manager.common_presentation.mvi.ShowSnackBar
import ru.alexbur.fintess_manager.common_presentation.session.ActiveRole
import ru.alexbur.fintess_manager.feature.calendar.domain.interactor.CalendarInteractor
import ru.alexbur.fintess_manager.feature.calendar.domain.models.Appointment
import ru.alexbur.fintess_manager.feature.calendar.domain.models.ClientOption
import ru.alexbur.fintess_manager.feature.calendar.domain.models.ClientOptionsPage
import ru.alexbur.fintess_manager.feature.calendar.domain.models.CreatedWorkouts
import ru.alexbur.fintess_manager.feature.calendar.domain.models.WorkoutDraft
import ru.alexbur.fintess_manager.feature.calendar.presentation.create.CreateAction
import ru.alexbur.fintess_manager.feature.calendar.presentation.create.CreateWorkoutViewModel
import kotlin.coroutines.Continuation
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class WorkoutFlowTest {
    private val session = TestSession()
    private val selection = CalendarSelection()
    private val calls = mutableListOf<Pair<WorkoutDraft, String>>()
    private val options = listOf(ClientOption("a", "Первый", 1), ClientOption("b", "Второй", 2))
    private var failWrite = false
    private var failPage = false
    private lateinit var late: Continuation<ClientOptionsPage>
    private val reads = mutableListOf<Pair<String, Int>>()
    private val repository =
        object : TestCalendarRepository() {
            override suspend fun getAppointments(
                startDate: LocalDate,
                endDate: LocalDate,
                role: ActiveRole,
                timeZone: String,
            ): List<Appointment> = emptyList()

            override suspend fun clients(
                query: String,
                limit: Int,
                offset: Int,
            ): ClientOptionsPage {
                reads.add(query to offset)
                assertEquals(20, limit)
                if (query == "Старый") return suspendCoroutine { late = it }
                if (failPage) error("Нет сети")
                return ClientOptionsPage(listOf(options[offset]), 2)
            }

            override suspend fun create(
                draft: WorkoutDraft,
                idempotencyKey: String,
            ): CreatedWorkouts {
                calls.add(draft to idempotencyKey)
                if (failWrite) error("Нет ответа")
                return CreatedWorkouts(draft.dates.indices.map { it.toLong() }, draft.relationshipId, draft.dates)
            }
        }

    private val handler =
        object : FitnessManagerErrorHandler {
            override fun handleError(error: Throwable) = ShowSnackBar(error.message.orEmpty())
        }

    private val interactor = CalendarInteractor(repository, session)
    private lateinit var form: CreateWorkoutViewModel

    private fun withForm(block: suspend TestScope.() -> Unit) =
        runTest {
            Dispatchers.setMain(StandardTestDispatcher(testScheduler))
            try {
                form = CreateWorkoutViewModel("2027-01-01", interactor, selection, handler)
                form.obtainAction(CreateAction.OpenPicker)
                assertTrue(
                    form.viewState.value.picker!!
                        .loading,
                )
                runCurrent()
                block()
            } finally {
                Dispatchers.resetMain()
            }
        }

    private fun fill() {
        form.obtainAction(CreateAction.PickClient("a"))
        form.obtainAction(CreateAction.Title(" Кардио "))
        form.obtainAction(CreateAction.Time("09:00"))
    }

    @Test
    fun newYearSelectionAndSuccessfulCreationReloadTheCalendar() =
        withForm {
            val calendar = CalendarViewModel(interactor, handler, selection)
            selection.show(LocalDate.parse("2026-12-31"))
            calendar.onResume()
            runCurrent()
            calendar.obtainAction(CalendarAction.DaySelected(1))
            calendar.obtainAction(CalendarAction.CreateWorkout)
            val route = assertIs<Navigation>(calendar.viewEvent.first()).route
            assertEquals(CreateWorkoutRoute("2027-01-01"), route)
            fill()
            form.obtainAction(CreateAction.Date(LocalDate.parse("2027-03-09")))
            form.obtainAction(CreateAction.ToggleDay(LocalDate.parse("2027-03-10")))
            form.obtainAction(CreateAction.ToggleDay(LocalDate.parse("2027-03-15")))
            repeat(2) { form.obtainAction(CreateAction.Save) }
            assertTrue(form.viewState.value.submitting)
            runCurrent()
            assertIs<PopBackStack>(form.viewEvent.first())
            val draft = calls.single().first
            assertEquals(listOf("2027-03-09", "2027-03-10"), draft.dates.map { it.toString() })
            assertEquals("Кардио", draft.title)
            assertEquals("09:00", draft.startTime)
            assertEquals("Europe/Moscow", draft.timeZone)
            assertEquals("a", draft.relationshipId)
            calendar.onResume()
            runCurrent()
            assertEquals(9, calendar.viewState.value.selectedDayNumber)
        }

    @Test
    fun onlyResumedCalendarReceivesCreatedWorkoutDateAfterRoleChanges() =
        withForm {
            val hidden = CalendarViewModel(interactor, handler, selection)
            val active = CalendarViewModel(interactor, handler, selection)
            runCurrent()
            val previous = hidden.viewState.value
            selection.show(LocalDate.parse("2027-03-09"))
            runCurrent()
            active.onResume()
            hidden.onResume()
            runCurrent()
            assertEquals(previous, hidden.viewState.value)
            assertEquals(9, active.viewState.value.selectedDayNumber)
            assertNull(selection.take())
        }

    @Test
    fun samePayloadKeepsKeyAfterFailureAndChangesGenerateNewKey() =
        withForm {
            fill()
            form.obtainAction(CreateAction.Time("2460"))
            form.obtainAction(CreateAction.Save)
            runCurrent()
            assertNotNull(form.viewState.value.error)
            assertTrue(calls.isEmpty())
            form.obtainAction(CreateAction.Time("1100"))
            failWrite = true
            repeat(2) {
                form.obtainAction(CreateAction.Save)
                runCurrent()
                assertFalse(form.viewState.value.busy)
                assertEquals("Нет ответа", form.viewState.value.error)
            }
            assertEquals(calls[0], calls[1])
            assertEquals(36, calls.first().second.length)
            failWrite = false
            form.obtainAction(CreateAction.Time("1200"))
            form.obtainAction(CreateAction.Save)
            runCurrent()
            assertNotEquals(calls[1].second, calls[2].second)
            assertTrue(form.viewState.value.submitted)
        }

    @Test
    fun searchCancelsStaleResponsesAndRetriesTheFailedPage() =
        withForm {
            form.obtainAction(CreateAction.Search("Старый"))
            advanceTimeBy(251)
            form.obtainAction(CreateAction.Search(" Новый "))
            advanceTimeBy(251)
            late.resume(ClientOptionsPage(emptyList(), 0))
            runCurrent()
            assertEquals(
                listOf(options.first()),
                form.viewState.value.picker!!
                    .clients,
            )
            failPage = true
            form.obtainAction(CreateAction.LoadPage)
            runCurrent()
            assertEquals(
                "Нет сети",
                form.viewState.value.picker!!
                    .error,
            )
            failPage = false
            form.obtainAction(CreateAction.LoadPage)
            runCurrent()
            assertEquals(
                options,
                form.viewState.value.picker!!
                    .clients,
            )
            assertFalse(
                form.viewState.value.picker!!
                    .hasMore,
            )
            assertEquals(listOf("Новый" to 0, "Новый" to 1, "Новый" to 1), reads.takeLast(3))
            form.obtainAction(CreateAction.PickClient("b"))
            assertNull(form.viewState.value.picker)
            assertEquals(options.last(), form.viewState.value.client)
        }

    @Test
    fun closingPickerCancelsLateResults() =
        withForm {
            form.obtainAction(CreateAction.Search("Старый"))
            advanceTimeBy(251)
            form.obtainAction(CreateAction.ClosePicker)
            late.resume(ClientOptionsPage(options, 2))
            runCurrent()
            assertNull(form.viewState.value.picker)
        }
}
