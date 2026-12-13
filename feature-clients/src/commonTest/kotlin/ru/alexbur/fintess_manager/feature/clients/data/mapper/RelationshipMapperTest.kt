package ru.alexbur.fintess_manager.feature.clients.data.mapper

import kotlinx.datetime.LocalDate
import ru.alexbur.fintess_manager.feature.clients.data.models.response.InvitationCodeResponse
import ru.alexbur.fintess_manager.feature.clients.data.models.response.InvitationResponse
import ru.alexbur.fintess_manager.feature.clients.data.models.response.TrainerDetailResponse
import ru.alexbur.fintess_manager.feature.clients.data.models.response.TrainerPreviewResponse
import ru.alexbur.fintess_manager.feature.clients.data.models.response.TrainerResponse
import ru.alexbur.fintess_manager.feature.clients.presentation.detail.formatTogether
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RelationshipMapperTest {
    @Test
    fun `trainer details and list share totals and display name`() {
        val mapper = TrainerMapper()
        val row = mapper.map(TrainerResponse("rel", "Иван", "Петров", 42))
        val detail = mapper.map(TrainerDetailResponse("rel", "Иван", "Петров", 42, "2024-03-01", 3))
        assertEquals("rel", row.relationshipId)
        assertEquals("Иван Петров", row.name)
        assertEquals(row.name, detail.name)
        assertEquals(row.totalWorkouts, detail.totalWorkouts)
        assertEquals(3, detail.remainingWorkouts)
        assertEquals("2 года", formatTogether(detail.clientSince, LocalDate(2026, 3, 1)))
        assertEquals("11 месяцев", formatTogether(detail.clientSince, LocalDate(2025, 2, 28)))
    }

    @Test
    fun `missing invitation maps to null and dates parse without time zone conversion`() {
        val mapper = InvitationMapper()
        assertNull(mapper.map(InvitationResponse(null)))
        val value = mapper.map(InvitationResponse(InvitationCodeResponse("IP-7X4K", "2026-03-31")))
        assertEquals(LocalDate(2026, 3, 31), value?.expiresOn)
        assertEquals("IP-7X4K", value?.code)
        val preview = mapper.map(TrainerPreviewResponse("Иван", "Петров", "Йога", 7))
        assertEquals("Иван Петров", preview.name)
        assertEquals("Йога", preview.specialty)
        assertEquals(7, preview.experienceYears)
    }
}
