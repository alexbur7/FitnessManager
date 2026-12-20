package ru.alexbur.fintess_manager.feature.login.presentation

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.*
import ru.alexbur.fintess_manager.feature.login.domain.interactor.LoginInteractor
import ru.alexbur.fintess_manager.feature.login.domain.models.GetOtp
import ru.alexbur.fintess_manager.feature.login.domain.models.Login
import ru.alexbur.fintess_manager.feature.login.domain.repository.LoginRepository
import ru.alexbur.fintess_manager.network.domain.ErrorModel
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {
    @Test
    fun normalizesEmailResendsReplacesCodeAndPreventsDuplicateSubmissions() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val repository = Repository()
        val model = LoginViewModel(LoginInteractor(repository)) { testScheduler.currentTime }
        try {
            model.enterEmail("bad..name@example.com")
            model.requestCode()
            assertFalse(model.viewState.value.canRequestCode)
            model.enterEmail("  First.Last@EXAMPLE.COM ")
            model.requestCode()
            model.requestCode()
            assertTrue(model.viewState.value.busy)
            runCurrent()
            assertEquals(listOf("first.last@example.com"), repository.emails)
            assertEquals(60, model.viewState.value.resendSeconds)
            model.requestCode()
            runCurrent()
            assertEquals(1, repository.emails.size)
            advanceTimeBy(60_000)
            runCurrent()
            model.requestCode()
            runCurrent()
            assertEquals(2, repository.emails.size)
            model.enterOtp("a01 2345１２")
            assertEquals("012345", model.viewState.value.otp)
            model.confirm()
            model.confirm()
            runCurrent()
            assertEquals(listOf("id-2" to "012345"), repository.codes)
            assertEquals(Unit, model.signedIn.first())
        } finally {
            model.viewModelScope.cancel()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun deliveryAndWrongCodeCanBeRetriedAndExpirationAllowsChangeOfAddress() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val repository = Repository()
        val model = LoginViewModel(LoginInteractor(repository)) { testScheduler.currentTime }
        try {
            model.enterEmail("name@example.com")
            repository.deliveryError = true
            model.requestCode()
            runCurrent()
            assertEquals(LoginError.Delivery, model.viewState.value.error)
            repository.deliveryError = false
            model.requestCode()
            runCurrent()
            model.enterOtp("999999")
            model.confirm()
            runCurrent()
            assertEquals(LoginError.InvalidCode, model.viewState.value.error)
            advanceTimeBy(300_000)
            runCurrent()
            assertFalse(model.viewState.value.canConfirm)
            assertTrue(model.viewState.value.canRequestCode)
            assertEquals(LoginError.Expired, model.viewState.value.error)
            model.changeEmail()
            assertNull(model.viewState.value.challenge)
            assertEquals("", model.viewState.value.otp)
        } finally {
            model.viewModelScope.cancel()
            Dispatchers.resetMain()
        }
    }

    private class Repository : LoginRepository {
        val emails = mutableListOf<String>()
        val codes = mutableListOf<Pair<String, String>>()
        var deliveryError = false

        override suspend fun getOtp(email: String): GetOtp {
            emails.add(email)
            if (deliveryError) throw ErrorModel("Cannot deliver", "OTP_DELIVERY_FAILED")
            return GetOtp("id-${emails.size}", 300, 60)
        }

        override suspend fun login(challengeId: String, otp: String): Login {
            codes.add(challengeId to otp)
            if (otp == "999999") throw ErrorModel("Wrong code", "INVALID_OTP")
            return Login("access", "refresh")
        }
    }
}
