package ru.alexbur.fintess_manager.feature.calendar.presentation

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import ru.alexbur.fintess_manager.common_presentation.error_handler.FitnessManagerErrorHandler
import ru.alexbur.fintess_manager.common_presentation.mvi.ShowSnackBar
import ru.alexbur.fintess_manager.common_presentation.session.ActiveRole
import ru.alexbur.fintess_manager.feature.calendar.domain.interactor.CalendarInteractor
import ru.alexbur.fintess_manager.feature.calendar.domain.models.Appointment
import kotlin.coroutines.Continuation
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class CalendarViewModelTest {
    private val requests = mutableListOf<Continuation<List<Appointment>>>()
    private val errors = mutableListOf<Throwable>()

    private val mondays = mutableListOf<LocalDate>()
    private val session = TestSession()
    private val repository =
        object : TestCalendarRepository() {
            // Моделируем ответ, который приходит даже после отмены запроса.
            override suspend fun getAppointments(
                startDate: LocalDate,
                endDate: LocalDate,
                role: ActiveRole,
                timeZone: String,
            ): List<Appointment> {
                mondays.add(startDate)
                assertEquals(startDate.plus(6, DateTimeUnit.DAY), endDate)
                assertEquals(session.role.value, role)
                assertEquals(session.timeZone, timeZone)
                return suspendCoroutine { requests.add(it) }
            }
        }

    private val errorHandler =
        object : FitnessManagerErrorHandler {
            override fun handleError(error: Throwable): ShowSnackBar {
                errors.add(error)
                return ShowSnackBar(error.message.orEmpty())
            }
        }

    private fun calendarTest(block: TestScope.(CalendarViewModel) -> Unit) =
        runTest {
            Dispatchers.setMain(StandardTestDispatcher(testScheduler))
            try {
                val model = CalendarViewModel(CalendarInteractor(repository, session), errorHandler)
                runCurrent()
                block(model)
            } finally {
                Dispatchers.resetMain()
            }
        }

    @Test
    fun `late results do not replace the selected week or its cached workouts`() =
        calendarTest { model ->
            model.obtainAction(CalendarAction.NextWeek)
            runCurrent()
            model.obtainAction(CalendarAction.NextWeek)
            runCurrent()

            val selected =
                model.viewState.value.days[1]
                    .number
            model.obtainAction(CalendarAction.DaySelected(selected))
            requests[2].resume(listOf(appointment(selected)))
            runCurrent()
            val loaded = model.viewState.value
            assertEquals("Кардио", loaded.workouts.single().title)
            assertFalse(loaded.isLoading)

            requests[1].resume(emptyList())
            requests[0].resumeWithException(IllegalStateException("Устаревший ответ"))
            runCurrent()
            assertEquals(loaded, model.viewState.value)
            assertTrue(errors.isEmpty())

            model.obtainAction(
                CalendarAction.DaySelected(
                    model.viewState.value.days
                        .first()
                        .number,
                ),
            )
            model.obtainAction(CalendarAction.DaySelected(selected))
            assertEquals(loaded, model.viewState.value)
        }

    @Test
    fun `obsolete error does not interrupt loading and current error can be retried`() =
        calendarTest { model ->
            model.obtainAction(CalendarAction.PreviousWeek)
            runCurrent()
            requests[0].resumeWithException(IllegalStateException("Устаревший ответ"))
            runCurrent()
            assertTrue(model.viewState.value.isLoading)
            assertFalse(model.viewState.value.isError)
            assertTrue(errors.isEmpty())

            val failure = IllegalStateException("Ошибка текущей недели")
            requests[1].resumeWithException(failure)
            runCurrent()
            assertEquals(failure, errors.single())
            assertTrue(model.viewState.value.isError)
            assertFalse(model.viewState.value.isLoading)

            model.obtainAction(CalendarAction.Retry)
            runCurrent()
            assertTrue(model.viewState.value.isLoading)
            assertFalse(model.viewState.value.isError)
            requests[2].resume(listOf(appointment(model.viewState.value.selectedDayNumber)))
            runCurrent()
            assertFalse(model.viewState.value.isLoading)
            assertEquals(
                "Кардио",
                model.viewState.value.workouts
                    .single()
                    .title,
            )
        }

    @Test
    fun `old role cannot overwrite the selected participant`() =
        calendarTest { model ->
            session.role.value = ActiveRole.Client
            runCurrent()
            val day = model.viewState.value.selectedDayNumber
            requests[1].resume(listOf(appointment(day), appointment(day).copy(id = 2L, trainerName = "Другой тренер")))
            runCurrent()
            requests[0].resume(emptyList())
            runCurrent()
            assertEquals(ActiveRole.Client, model.viewState.value.role)
            assertEquals(
                listOf("Тренер", "Другой тренер"),
                model.viewState.value.workouts
                    .map { it.participant },
            )
        }

    private fun appointment(dayNumber: Int) =
        Appointment(
            id = 1L,
            date = (0..6).map { mondays.last().plus(it, DateTimeUnit.DAY) }.first { it.dayOfMonth == dayNumber },
            relationshipId = "r1",
            trainerName = "Тренер",
            time = "09:00",
            endTime = "10:00",
            title = "Кардио",
            clientName = "Клиент",
            status = Appointment.Status.ACTIVE,
        )
}
