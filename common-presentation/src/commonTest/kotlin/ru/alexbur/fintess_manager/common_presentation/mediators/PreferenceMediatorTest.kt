package ru.alexbur.fintess_manager.common_presentation.mediators

import com.russhwolf.settings.MapSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
class PreferenceMediatorTest {
    @Test
    fun installationIdSurvivesReopeningAndDiffersByInstallationAndServer() {
        val settings = MapSettings()
        val endpoint = "https://fitness.example.com/"
        val id = PreferenceMediatorImpl(endpoint, settings).installationId

        assertEquals(id, Uuid.parse(id).toString())
        assertEquals(id, PreferenceMediatorImpl(endpoint, settings).installationId)
        assertNotEquals(id, PreferenceMediatorImpl(endpoint, MapSettings()).installationId)
        assertNotEquals(id, PreferenceMediatorImpl("https://other.example.com/", settings).installationId)
    }
}
