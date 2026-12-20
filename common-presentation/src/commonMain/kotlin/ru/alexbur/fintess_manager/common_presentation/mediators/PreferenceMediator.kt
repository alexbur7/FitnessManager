package ru.alexbur.fintess_manager.common_presentation.mediators

interface PreferenceMediator {
    val installationId: String
    val accessToken: String
    val refreshToken: String

    fun saveTokens(
        accessToken: String,
        refreshToken: String,
    )
}
