package ru.alexbur.fintess_manager.feature.login.presentation

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import ru.alexbur.fintess_manager.feature.login.domain.interactor.LoginInteractor
import ru.alexbur.fintess_manager.feature.login.domain.models.GetOtp
import ru.alexbur.fintess_manager.feature.login.domain.models.Login
import ru.alexbur.fintess_manager.feature.login.domain.repository.LoginRepository
import ru.alexbur.fintess_manager.network.domain.ErrorModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {
    @Test
    fun normalizesEmailResendsReplacesCodeAndPreventsDuplicateSubmissions() =
        runTest {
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
    fun deliveryAndWrongCodeCanBeRetriedAndExpirationAllowsChangeOfAddress() =
        runTest {
            Dispatchers.setMain(StandardTestDispatcher(testScheduler))
            val repository = Repository()
            val model = LoginViewModel(LoginInteractor(repository)) { testScheduler.currentTime }
            try {
                model.enterEmail("name@example.com")
                repository.deliveryError = true
                model.requestCode()
                runCurrent()
                assertEquals(LoginError.Delivery, model.viewState.value.error)
                assertEquals(60, model.viewState.value.resendSeconds)
                model.requestCode()
                runCurrent()
                assertEquals(1, repository.emails.size)
                assertFalse(model.viewState.value.canRequestCode)
                model.changeEmail()
                assertFalse(model.viewState.value.showCodeStep)
                model.requestCode()
                runCurrent()
                assertEquals(1, repository.emails.size)

                repository.deliveryError = false
                advanceTimeBy(60_000)
                runCurrent()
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

    @Test
    fun failedResendClearsOldCodeAndWaitsBeforeRetrying() =
        runTest {
            Dispatchers.setMain(StandardTestDispatcher(testScheduler))
            val repository = Repository()
            val model = LoginViewModel(LoginInteractor(repository)) { testScheduler.currentTime }
            try {
                model.enterEmail("name@example.com")
                model.requestCode()
                runCurrent()
                model.enterOtp("012345")
                assertTrue(model.viewState.value.canConfirm)
                advanceTimeBy(60_000)
                runCurrent()

                repository.deliveryError = true
                model.requestCode()
                runCurrent()
                val failed = model.viewState.value
                assertEquals(LoginError.Delivery, failed.error)
                assertEquals("", failed.otp, "A failed resend invalidates the previous code")
                assertFalse(failed.canConfirm)
                assertEquals(60, failed.resendSeconds)
                assertFalse(failed.canRequestCode)
                model.confirm()
                runCurrent()
                assertTrue(repository.codes.isEmpty())

                repository.deliveryError = false
                advanceTimeBy(59_999)
                model.requestCode()
                runCurrent()
                assertEquals(2, repository.emails.size)
                assertFalse(model.viewState.value.canRequestCode)
                advanceTimeBy(1)
                runCurrent()
                assertTrue(model.viewState.value.canRequestCode)
                model.requestCode()
                runCurrent()
                assertEquals(3, repository.emails.size)
                assertEquals(
                    "id-3",
                    model.viewState.value.challenge
                        ?.challengeId,
                )
                assertEquals("", model.viewState.value.otp)
            } finally {
                model.viewModelScope.cancel()
                Dispatchers.resetMain()
            }
        }

    @Test
    fun rateLimitedResendPreservesTheCurrentCodeForConfirmation() =
        runTest {
            Dispatchers.setMain(StandardTestDispatcher(testScheduler))
            val repository = Repository()
            val model = LoginViewModel(LoginInteractor(repository)) { testScheduler.currentTime }
            try {
                model.enterEmail("name@example.com")
                model.requestCode()
                runCurrent()
                model.enterOtp("012345")
                advanceTimeBy(60_000)
                runCurrent()

                repository.rateLimitError = true
                model.requestCode()
                runCurrent()
                val rejected = model.viewState.value
                assertEquals(LoginError.RateLimited, rejected.error)
                assertEquals("id-1", rejected.challenge?.challengeId)
                assertEquals("012345", rejected.otp)
                assertTrue(rejected.canConfirm)

                model.confirm()
                runCurrent()
                assertEquals(listOf("id-1" to "012345"), repository.codes)
                assertEquals(Unit, model.signedIn.first())
            } finally {
                model.viewModelScope.cancel()
                Dispatchers.resetMain()
            }
        }

    @Test
    fun returningToTheSameNormalizedAddressReopensTheExistingChallenge() =
        runTest {
            Dispatchers.setMain(StandardTestDispatcher(testScheduler))
            val repository = Repository()
            val model = LoginViewModel(LoginInteractor(repository)) { testScheduler.currentTime }
            try {
                model.enterEmail("name@example.com")
                model.requestCode()
                runCurrent()
                advanceTimeBy(15_000)
                runCurrent()
                model.changeEmail()
                model.enterEmail("  NAME@EXAMPLE.COM  ")
                assertTrue(model.viewState.value.canReturnToCode)
                model.requestCode()
                runCurrent()

                assertEquals(listOf("name@example.com"), repository.emails)
                assertEquals(
                    "id-1",
                    model.viewState.value.challenge
                        ?.challengeId,
                )
                assertEquals(45, model.viewState.value.resendSeconds)
                model.enterOtp("012345")
                model.confirm()
                runCurrent()
                assertEquals(listOf("id-1" to "012345"), repository.codes)
            } finally {
                model.viewModelScope.cancel()
                Dispatchers.resetMain()
            }
        }

    private class Repository : LoginRepository {
        val emails = mutableListOf<String>()
        val codes = mutableListOf<Pair<String, String>>()
        var deliveryError = false
        var rateLimitError = false

        override suspend fun getOtp(email: String): GetOtp {
            emails.add(email)
            if (deliveryError) throw ErrorModel("Cannot deliver", "OTP_DELIVERY_FAILED")
            if (rateLimitError) throw ErrorModel("Too many requests", "OTP_RATE_LIMIT")
            return GetOtp("id-${emails.size}", 300, 60)
        }

        override suspend fun login(
            challengeId: String,
            otp: String,
        ): Login {
            codes.add(challengeId to otp)
            if (otp == "999999") throw ErrorModel("Wrong code", "INVALID_OTP")
            return Login("access", "refresh")
        }
    }
}
