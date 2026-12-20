package ru.alexbur.fintess_manager.common_presentation.mediators

interface PreferenceMediator {
    val installationId: String
    var accessToken: String
    var refreshToken: String
}
