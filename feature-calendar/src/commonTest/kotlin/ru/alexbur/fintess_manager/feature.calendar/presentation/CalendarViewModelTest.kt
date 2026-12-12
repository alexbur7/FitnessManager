package ru.alexbur.fintess_manager.feature.calendar.presentation

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import ru.alexbur.fintess_manager.common_presentation.error_handler.FitnessManagerErrorHandler
import ru.alexbur.fintess_manager.common_presentation.mvi.ShowSnackBar
import ru.alexbur.fintess_manager.feature.calendar.domain.interactor.CalendarInteractor
import ru.alexbur.fintess_manager.feature.calendar.domain.models.Appointment
import ru.alexbur.fintess_manager.feature.calendar.domain.repository.CalendarRepository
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

    private val repository = object : CalendarRepository {
        // Моделируем ответ, который приходит даже после отмены запроса.
        override suspend fun getAppointments(startDate: String, endDate: String): List<Appointment> =
            suspendCoroutine { requests.add(it) }
    }

    private val errorHandler = object : FitnessManagerErrorHandler {
        override fun handleError(error: Throwable): ShowSnackBar {
            errors.add(error)
            return ShowSnackBar(error.message.orEmpty())
        }
    }

    private fun calendarTest(block: TestScope.(CalendarViewModel) -> Unit) = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val model = CalendarViewModel(CalendarInteractor(repository), errorHandler)
            runCurrent()
            block(model)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `late results do not replace the selected week or its cached workouts`() = calendarTest { model ->
        model.obtainAction(CalendarAction.NextWeek)
        runCurrent()
        model.obtainAction(CalendarAction.NextWeek)
        runCurrent()

        val selected = model.viewState.value.days[1].number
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

        model.obtainAction(CalendarAction.DaySelected(model.viewState.value.days.first().number))
        model.obtainAction(CalendarAction.DaySelected(selected))
        assertEquals(loaded, model.viewState.value)
    }

    @Test
    fun `obsolete error does not interrupt loading and current error can be retried`() = calendarTest { model ->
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
        assertEquals("Кардио", model.viewState.value.workouts.single().title)
    }

    private fun appointment(dayNumber: Int) = Appointment(
        id = 1L,
        dayNumber = dayNumber,
        time = "09:00",
        duration = "60 мин",
        title = "Кардио",
        clientName = "Клиент",
        status = Appointment.Status.ACTIVE,
    )
}
