package ru.alexbur.fintess_manager.common_presentation.mediators

import com.russhwolf.settings.Settings
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

internal class PreferenceMediatorImpl(
    private val scope: String,
    private val settings: Settings = Settings(),
) : PreferenceMediator {

    @OptIn(ExperimentalUuidApi::class)
    override val installationId: String by lazy {
        val key = "installation_id_$scope"
        settings.getStringOrNull(key) ?: Uuid.random().toString().also { settings.putString(key, it) }
    }

    override var accessToken: String
        get() = settings.getString("access_token_$scope", "")
        set(value) {
            settings.putString("access_token_$scope", value)
        }
    override var refreshToken: String
        get() = settings.getString("refresh_token_$scope", "")
        set(value) {
            settings.putString("refresh_token_$scope", value)
        }
}
