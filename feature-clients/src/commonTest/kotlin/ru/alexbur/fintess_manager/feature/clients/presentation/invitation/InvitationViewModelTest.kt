package ru.alexbur.fintess_manager.feature.clients.presentation.invitation

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import kotlinx.datetime.Clock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn
import ru.alexbur.fintess_manager.common_presentation.error_handler.FitnessManagerErrorHandler
import ru.alexbur.fintess_manager.common_presentation.mvi.ShowSnackBar
import ru.alexbur.fintess_manager.feature.clients.domain.interactor.RelationshipsInteractor
import ru.alexbur.fintess_manager.feature.clients.domain.models.Invitation
import ru.alexbur.fintess_manager.feature.clients.domain.models.TrainerPreview
import ru.alexbur.fintess_manager.feature.clients.domain.repository.InvitationsRepository
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalCoroutinesApi::class, ExperimentalUuidApi::class)
class InvitationViewModelTest {
    private val repository = FakeRepository()
    private val model =
        InvitationViewModel(
            RelationshipsInteractor(repository),
            object : FitnessManagerErrorHandler {
                override fun handleError(error: Throwable) = ShowSnackBar(error.message.orEmpty())
            },
        )

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `missing invitation allows generation and retries preserve key until success`() =
        runTest {
            model.showInvite()
            runCurrent()
            assertNull(invite().code)
            repository.failNextPost = true
            model.renew()
            model.renew()
            runCurrent()
            assertEquals("timeout", invite().error)
            val key = repository.creationKeys.single()
            assertEquals(key, Uuid.parse(key).toString())
            model.retryInvite()
            runCurrent()
            assertEquals(listOf(key, key), repository.creationKeys)
            assertEquals("IP-7X4K", invite().code)
            assertEquals("Действителен 7 дней", invite().validity)
            model.renew()
            runCurrent()
            assertNotEquals(key, repository.creationKeys.last())
        }

    @Test
    fun `stale preview cannot replace a different trainer or reopen a dismissed sheet`() =
        runTest {
            model.showConnect()
            model.edit("IP-SLOW")
            runCurrent()
            assertTrue(connect().searching)
            model.edit(" ip-7x4k ")
            runCurrent()
            assertEquals("Тренер", connect().trainer)
            assertEquals("Силовые — 5 лет", connect().description)
            repository.slow.complete(TrainerPreview("Другой", "Йога", 4))
            runCurrent()
            assertEquals("Тренер", connect().trainer)
            model.edit("IP-7X4")
            assertNull(connect().trainer)
            model.confirm()
            runCurrent()
            assertTrue(repository.connections.isEmpty())
            model.edit("IP-7X4K")
            model.close()
            runCurrent()
            assertEquals(InvitationState.Hidden, model.viewState.value)
        }

    @Test
    fun `connection is explicit and retries reuse the key`() =
        runTest {
            model.showConnect()
            model.edit("IP-7X4K")
            runCurrent()
            assertTrue(repository.connections.isEmpty())
            repository.failNextPost = true
            model.confirm()
            model.confirm()
            runCurrent()
            assertEquals("timeout", connect().error)
            val attempt = repository.connections.single()
            assertEquals("IP-7X4K", attempt.first)
            assertEquals(attempt.second, Uuid.parse(attempt.second).toString())
            model.confirm()
            runCurrent()
            assertEquals(listOf(attempt, attempt), repository.connections)
            assertEquals(InvitationState.Hidden, model.viewState.value)
        }

    @Test
    fun `another code after a timeout requires a new key`() =
        runTest {
            model.showConnect()
            model.edit("IP-7X4K")
            runCurrent()
            repository.failNextPost = true
            model.confirm()
            runCurrent()
            model.edit("IP-ABCD")
            runCurrent()
            model.confirm()
            runCurrent()
            assertNotEquals(repository.connections.first().second, repository.connections.last().second)
        }

    private fun invite() = assertIs<InvitationState.Invite>(model.viewState.value)

    private fun connect() = assertIs<InvitationState.Connect>(model.viewState.value)

    private class FakeRepository : InvitationsRepository {
        val slow = CompletableDeferred<TrainerPreview>()
        val creationKeys = mutableListOf<String>()
        val connections = mutableListOf<Pair<String, String>>()
        var failNextPost = false

        override suspend fun current(): Invitation? = null

        override suspend fun create(key: String): Invitation {
            creationKeys.add(key)
            checkPost()
            val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
            return Invitation("IP-7X4K", today.plus(6, DateTimeUnit.DAY))
        }

        override suspend fun preview(code: String): TrainerPreview {
            if (code == "IP-SLOW") return withContext(NonCancellable) { slow.await() }
            return TrainerPreview("Тренер", "Силовые", 5)
        }

        override suspend fun connect(
            code: String,
            key: String,
        ): String {
            connections.add(code to key)
            checkPost()
            return "rel-1"
        }

        private fun checkPost() {
            if (failNextPost) {
                failNextPost = false
                error("timeout")
            }
        }
    }
}
