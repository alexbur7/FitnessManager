package ru.alexbur.fintess_manager.feature.login.data.repository

import kotlinx.coroutines.withContext
import ru.alexbur.fintess_manager.common_presentation.mediators.PreferenceMediator
import ru.alexbur.fintess_manager.core.DispatcherProvider
import ru.alexbur.fintess_manager.feature.login.data.api.LoginApi
import ru.alexbur.fintess_manager.feature.login.data.mapper.LoginMapper
import ru.alexbur.fintess_manager.feature.login.domain.models.GetOtp
import ru.alexbur.fintess_manager.feature.login.domain.models.Login
import ru.alexbur.fintess_manager.feature.login.domain.repository.LoginRepository

internal class LoginRepositoryImpl(
    private val api: LoginApi,
    private val mapper: LoginMapper,
    private val dispatcherProvider: DispatcherProvider,
    private val preferenceMediator: PreferenceMediator,
) : LoginRepository {

    override suspend fun getOtp(email: String): GetOtp = withContext(dispatcherProvider.io()) {
        mapper.map(api.getOtp(email))
    }

    override suspend fun login(
        challengeId: String,
        otp: String
    ): Login = withContext(dispatcherProvider.io()) {
        mapper.map(api.login(challengeId, otp)).also {
            preferenceMediator.refreshToken = it.refreshToken
            preferenceMediator.accessToken = it.accessToken
        }
    }
}
