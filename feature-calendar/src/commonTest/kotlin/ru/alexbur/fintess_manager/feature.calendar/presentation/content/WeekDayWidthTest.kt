package ru.alexbur.fintess_manager.feature.calendar.presentation.content

import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WeekDayWidthTest {
    @Test
    fun `all seven days fit between the navigation buttons on compact screens`() {
        for (density in listOf(1f, 2f, 2.75f, 3f)) {
            with(Density(density)) {
                for (width in listOf(360.dp, 375.dp)) {
                    val stripWidth = width.roundToPx() - 2 * 48.dp.roundToPx()
                    val cellWidth = weekDayWidth(stripWidth, dayCount = 7).roundToPx()
                    val remaining = stripWidth - 7 * cellWidth
                    assertTrue(remaining in 0..6, "Unused pixels at $width, density $density: $remaining")
                    assertTrue(cellWidth >= 37.dp.roundToPx())
                }
            }
        }
    }

    @Test
    fun `wide screens keep the original width and leave space between days`() {
        with(Density(2f)) {
            val stripWidth = 600.dp.roundToPx() - 2 * 48.dp.roundToPx()
            val cellWidth = weekDayWidth(stripWidth, dayCount = 7)
            assertEquals(43.dp, cellWidth)
            assertTrue(stripWidth > 7 * cellWidth.roundToPx())
        }
    }
}
