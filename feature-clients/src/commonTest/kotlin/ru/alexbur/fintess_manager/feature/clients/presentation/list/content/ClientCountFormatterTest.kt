package ru.alexbur.fintess_manager.feature.clients.presentation.list.content

import kotlin.test.Test
import kotlin.test.assertEquals

class ClientCountFormatterTest {

    @Test
    fun `client count selects the form for the final digit`() {
        for (count in listOf(1, 21, 41, 101, 1001)) {
            assertEquals("$count клиент", formatClientCount(count))
        }
        for (count in listOf(2, 3, 4, 22, 104, 1003)) {
            assertEquals("$count клиента", formatClientCount(count))
        }
        for (count in listOf(0, 5, 9, 10, 25, 1000)) {
            assertEquals("$count клиентов", formatClientCount(count))
        }
    }

    @Test
    fun `endings from eleven to fourteen override the final digit`() {
        for (count in listOf(11, 12, 13, 14, 111, 212, 1013, 2014)) {
            assertEquals("$count клиентов", formatClientCount(count))
        }
    }
}
