package ru.alexbur.fintess_manager.common_presentation.mediators

import com.russhwolf.settings.MapSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
class PreferenceMediatorTest {
    private val endpoint = "https://fitness.example.com/"

    @Test
    fun installationIdAndTokensSurviveReopeningAndAreScopedByServer() {
        val storage = MemoryStorage()
        val original = open(storage)
        original.saveTokens("access", "refresh")

        val reopened = open(storage)
        assertEquals(original.installationId, Uuid.parse(reopened.installationId).toString())
        assertEquals("access", reopened.accessToken)
        assertEquals("refresh", reopened.refreshToken)

        val other = PreferenceMediatorImpl("https://other.example.com/", { storage }, { MapSettings() })
        assertNotEquals(original.installationId, other.installationId)
        assertEquals("", other.accessToken)
        reopened.saveTokens("", "")
        assertEquals("", open(storage).accessToken)
        assertEquals("", open(storage).refreshToken)
    }

    @Test
    fun restoredLegacySettingsCannotRestoreAnInstallationOrItsSession() {
        val original = open(MemoryStorage())
        original.saveTokens("access", "refresh")
        val restoredSettings =
            MapSettings(
                "installation_id_$endpoint" to original.installationId,
                "access_token_$endpoint" to original.accessToken,
                "refresh_token_$endpoint" to original.refreshToken,
                "access_token_key" to "older-access",
                "refresh_token_key" to "older-refresh",
                "unrelated_setting" to "keep",
            )

        val restored = open(MemoryStorage(), restoredSettings)
        assertNotEquals(original.installationId, restored.installationId)
        assertEquals("", restored.accessToken)
        assertEquals("", restored.refreshToken)
        assertEquals(setOf("unrelated_setting"), restoredSettings.keys)
        assertEquals("keep", restoredSettings.getStringOrNull("unrelated_setting"))
    }

    @Test
    fun unavailableStorageAllowsAMemoryOnlySession() {
        val settings = MapSettings("unrelated_setting" to "keep")
        val unavailable = PreferenceMediatorImpl(endpoint, { error("Storage unavailable") }, { settings })
        val id = unavailable.installationId
        unavailable.saveTokens("temporary access", "temporary refresh")

        assertEquals(id, unavailable.installationId)
        assertEquals("temporary access", unavailable.accessToken)
        assertEquals("temporary refresh", unavailable.refreshToken)
        assertEquals(setOf("unrelated_setting"), settings.keys)
        assertEquals("", open(MemoryStorage(), settings).accessToken)
    }

    private fun open(
        storage: MemoryStorage,
        legacy: MapSettings = MapSettings(),
    ) = PreferenceMediatorImpl(endpoint, { storage }, { legacy })

    private class MemoryStorage : SessionStorage {
        private val values = mutableMapOf<String, String>()

        override fun read(scope: String) = values[scope]

        override fun write(
            scope: String,
            value: String,
        ) {
            values[scope] = value
        }
    }
}
