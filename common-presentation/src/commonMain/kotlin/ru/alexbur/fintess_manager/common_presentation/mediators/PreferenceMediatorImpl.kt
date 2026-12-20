package ru.alexbur.fintess_manager.common_presentation.mediators

import com.russhwolf.settings.Settings

internal class PreferenceMediatorImpl(private val scope: String) : PreferenceMediator {

    private val settings: Settings by lazy { Settings() }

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
