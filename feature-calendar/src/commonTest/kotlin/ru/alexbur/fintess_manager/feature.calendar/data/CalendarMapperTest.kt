package ru.alexbur.fintess_manager.feature.calendar.data

import kotlinx.datetime.LocalDate
import ru.alexbur.fintess_manager.feature.calendar.data.mapper.CalendarMapper
import ru.alexbur.fintess_manager.feature.calendar.data.models.response.AppointmentResponse
import ru.alexbur.fintess_manager.feature.calendar.data.models.response.ClientOptionResponse
import ru.alexbur.fintess_manager.feature.calendar.data.models.response.ClientOptionsResponse
import ru.alexbur.fintess_manager.feature.calendar.data.models.response.CreatedWorkoutsResponse
import ru.alexbur.fintess_manager.feature.calendar.domain.models.Appointment
import ru.alexbur.fintess_manager.feature.calendar.domain.models.WorkoutDraft
import kotlin.test.Test
import kotlin.test.assertEquals

class CalendarMapperTest {
    private val mapper = CalendarMapper()

    @Test
    fun fullDateBothNamesAndRelationshipAreRetained() {
        val dto =
            AppointmentResponse(
                id = 42L,
                relationshipId = "rel-7",
                date = "2027-01-05",
                time = "10:30",
                endTime = "11:30",
                title = "Кардио",
                clientName = "Клиент А",
                trainerName = "Тренер Б",
                status = "active",
            )
        val appointment = mapper.map(dto)
        assertEquals(LocalDate(2027, 1, 5), appointment.date)
        assertEquals("rel-7", appointment.relationshipId)
        assertEquals("Клиент А", appointment.clientName)
        assertEquals("Тренер Б", appointment.trainerName)
        assertEquals("11:30", appointment.endTime)
        assertEquals(Appointment.Status.ACTIVE, appointment.status)
    }

    @Test
    fun searchResultRetainsFilteredTotalAndProvidesCreationId() {
        val dto = ClientOptionsResponse(listOf(ClientOptionResponse("rel-7", "Иван", "Иванов", 5)), 23)
        val page = mapper.map(dto)
        assertEquals(23, page.total)
        val client = page.clients.single()
        assertEquals("Иван Иванов", client.name)
        assertEquals(5, client.remainingWorkouts)
        val dates = listOf(LocalDate(2027, 1, 5), LocalDate(2027, 1, 8))
        val draft = WorkoutDraft(client.relationshipId, dates, "10:30", "Кардио", "Europe/Moscow")
        val request = mapper.map(draft)
        assertEquals("rel-7", request.relationshipId)
        assertEquals(listOf("2027-01-05", "2027-01-08"), request.dates)
        assertEquals("Europe/Moscow", request.timeZone)
        assertEquals(60, request.durationMinutes)
        val created = mapper.map(CreatedWorkoutsResponse(listOf(42L, 43L), "rel-7", request.dates))
        assertEquals(dates, created.dates)
        assertEquals(listOf(42L, 43L), created.appointmentIds)
    }
}
