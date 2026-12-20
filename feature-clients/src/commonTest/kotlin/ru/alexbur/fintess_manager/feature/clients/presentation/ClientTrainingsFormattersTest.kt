package ru.alexbur.fintess_manager.feature.clients.presentation

import kotlinx.datetime.LocalDate
import ru.alexbur.fintess_manager.feature.clients.domain.models.ClientTrainingStatus
import ru.alexbur.fintess_manager.feature.clients.presentation.detail.buildSectionTitle
import ru.alexbur.fintess_manager.feature.clients.presentation.detail.computeInitials
import ru.alexbur.fintess_manager.feature.clients.presentation.detail.formatClientSince
import ru.alexbur.fintess_manager.feature.clients.presentation.detail.formatTogether
import ru.alexbur.fintess_manager.feature.clients.presentation.detail.formatWeight
import kotlin.test.Test
import kotlin.test.assertEquals

class ClientTrainingsFormattersTest {
    @Test
    fun `formatWeight rounds to one decimal digit`() {
        assertEquals("68.4", formatWeight(68.44))
    }

    @Test
    fun weightRoundingCarriesIntoWholeKilograms() {
        assertEquals("69.0", formatWeight(68.96))
    }

    @Test
    fun `formatClientSince renders genitive month name`() {
        assertEquals("1 марта 2026", formatClientSince(LocalDate(2026, 3, 1)))
    }

    @Test
    fun `buildSectionTitle pluralizes single training`() {
        assertEquals(
            "Сегодня — 1 тренировка",
            buildSectionTitle(count = 1, isToday = true, dayName = "Пн"),
        )
    }

    @Test
    fun `buildSectionTitle pluralizes few trainings`() {
        assertEquals(
            "Пн — 2 тренировки",
            buildSectionTitle(count = 2, isToday = false, dayName = "Пн"),
        )
    }

    @Test
    fun `buildSectionTitle pluralizes many trainings`() {
        assertEquals(
            "Пн — 5 тренировок",
            buildSectionTitle(count = 5, isToday = false, dayName = "Пн"),
        )
    }

    @Test
    fun sectionTitleUsesTeenExceptionBeforeLastDigit() {
        for (count in 11..14) {
            assertEquals("Сегодня — $count тренировок", buildSectionTitle(count, isToday = true, dayName = "Пн"))
        }
        assertEquals("Сегодня — 21 тренировка", buildSectionTitle(21, isToday = true, dayName = "Пн"))
        assertEquals("Сегодня — 24 тренировки", buildSectionTitle(24, isToday = true, dayName = "Пн"))
    }

    @Test
    fun relationshipDurationCountsFirstDayAndClampsFutureStart() {
        val today = LocalDate(2024, 3, 1)
        assertEquals("2 дня", formatTogether(LocalDate(2024, 2, 29), today))
        assertEquals("1 день", formatTogether(today, today))
        assertEquals("1 день", formatTogether(LocalDate(2024, 3, 2), today))
    }

    @Test
    fun `computeInitials takes first two initials`() {
        assertEquals("ИИ", computeInitials("Иван Иванов"))
    }

    @Test
    fun `ClientTrainingStatus create falls back to SOON for unknown value`() {
        assertEquals(ClientTrainingStatus.SOON, ClientTrainingStatus.create("bogus"))
    }
}
