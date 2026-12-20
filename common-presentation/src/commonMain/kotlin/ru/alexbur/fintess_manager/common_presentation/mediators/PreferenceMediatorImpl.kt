package ru.alexbur.fintess_manager.common_presentation.mediators

import com.russhwolf.settings.Settings
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.concurrent.Volatile
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

internal class PreferenceMediatorImpl(
    private val scope: String,
    openStorage: () -> SessionStorage?,
    legacySettings: () -> Settings = { Settings() },
) : PreferenceMediator {
    private val storage =
        runCatching {
            discardLegacySession(legacySettings())
            openStorage()
        }.getOrNull()

    @Volatile
    private var session =
        runCatching {
            storage?.read(scope)?.let { Json.decodeFromString<StoredSession>(it) }
        }.getOrNull() ?: newSession()

    override val installationId: String get() = session.installationId

    override val accessToken: String get() = session.accessToken
    override val refreshToken: String get() = session.refreshToken

    override fun saveTokens(
        accessToken: String,
        refreshToken: String,
    ) {
        val updated = session.copy(accessToken = accessToken, refreshToken = refreshToken)
        session = updated
        runCatching { storage?.write(scope, Json.encodeToString(updated)) }
    }

    @OptIn(ExperimentalUuidApi::class)
    private fun newSession() =
        StoredSession(Uuid.random().toString()).also {
            runCatching { storage?.write(scope, Json.encodeToString(it)) }
        }

    private fun discardLegacySession(settings: Settings) {
        settings.keys
            .filter {
                it.startsWith("installation_id_") || it.startsWith("access_token_") || it.startsWith("refresh_token_")
            }.forEach(settings::remove)
    }
}

@Serializable
private data class StoredSession(
    val installationId: String,
    val accessToken: String = "",
    val refreshToken: String = "",
)
