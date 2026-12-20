package ru.alexbur.fintess_manager.feature.progress

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import ru.alexbur.fintess_manager.common_presentation.error_handler.FitnessManagerErrorHandler
import ru.alexbur.fintess_manager.common_presentation.mvi.ShowSnackBar
import ru.alexbur.fintess_manager.feature.progress.data.ProgressMapper
import ru.alexbur.fintess_manager.feature.progress.data.ProgressResponse
import ru.alexbur.fintess_manager.feature.progress.data.WeightRequest
import ru.alexbur.fintess_manager.feature.progress.data.WeightResponse
import ru.alexbur.fintess_manager.feature.progress.domain.Progress
import ru.alexbur.fintess_manager.feature.progress.domain.ProgressInteractor
import ru.alexbur.fintess_manager.feature.progress.domain.ProgressRepository
import ru.alexbur.fintess_manager.feature.progress.domain.Weighing
import ru.alexbur.fintess_manager.feature.progress.presentation.ProgressViewModel
import ru.alexbur.fintess_manager.feature.progress.presentation.chartSeries
import ru.alexbur.fintess_manager.feature.progress.presentation.formatDelta
import ru.alexbur.fintess_manager.feature.progress.presentation.parseTenths
import ru.alexbur.fintess_manager.network.domain.ErrorModel
import kotlin.coroutines.Continuation
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ProgressTest {
    private val first = LocalDate(2026, 6, 18)
    private val second = LocalDate(2026, 6, 19)

    @Test
    fun acceptsRussianAndDecimalKeyboardInput() {
        assertEquals(824, parseTenths("82,4"))
        assertEquals(824, parseTenths("82.4"))
        assertEquals(820, parseTenths("82"))
        listOf("", "0", "0.0", "1.21", "1e2", "1000", "-2", "42,").forEach { assertNull(parseTenths(it)) }
    }

    @Test
    fun responseMappingSortsHistoryAndMatchesWireFormat() {
        val dto =
            Json.decodeFromString<ProgressResponse>(
                """{"goal_tenths":null,"workouts":47,"history":[{"date":"2026-06-19","tenths":824},{"date":"2026-06-18","tenths":836}]}""",
            )
        val history = ProgressMapper().map(dto)
        assertEquals("""{"tenths":824}""", Json.encodeToString(WeightRequest(824)))
        assertEquals(47, history.workouts)
        assertEquals(2, history.history.size)
        assertEquals(836, history.start)
        assertEquals(824, history.current)
        assertEquals(824, history.minimum)
        assertEquals("↓ −1.2 кг", formatDelta(history.delta!!))
        val series = chartSeries(history)
        assertNull(series.goal)
        assertTrue(series.points.first().y < series.points.last().y)
        assertTrue(series.points.first().x < series.points.last().x)
    }

    @Test
    fun chartHandlesEmptySingleAndFlatSeries() {
        val empty = Progress(null, 0, emptyList())
        assertTrue(chartSeries(empty).points.isEmpty())
        val single = empty.copy(history = listOf(Weighing(first, 780)))
        assertEquals(0.5f, chartSeries(single).points.single().x)
        val constant = single.copy(history = single.history + Weighing(second, 780))
        assertTrue(chartSeries(constant).points.all { it.y == 0.5f })
        val withGoal = chartSeries(constant.copy(goalTenths = 750))
        assertTrue(withGoal.goal!! in 0f..1f)
        assertTrue(withGoal.goal > withGoal.points.last().y)
    }

    @Test
    fun malformedResponseDoesNotCreateInventedMeasurements() {
        val mapper = ProgressMapper()
        val point = WeightResponse("2026-05-01", 810)
        val empty = ProgressResponse(750, 3, emptyList())
        assertNull(mapper.map(empty).current)
        assertFailsWith<IllegalArgumentException> { mapper.map(empty.copy(history = listOf(point, point))) }
        assertFailsWith<IllegalArgumentException> { mapper.map(empty.copy(history = listOf(point.copy(tenths = 0)))) }
        assertFailsWith<IllegalArgumentException> { mapper.map(empty.copy(history = listOf(point.copy(date = "2026-02-31")))) }
    }

    private val saved = Progress(750, 47, listOf(Weighing(first, 824)))
    private val errors = mutableListOf<Throwable>()
    private val handler =
        object : FitnessManagerErrorHandler {
            override fun handleError(error: Throwable): ShowSnackBar {
                errors.add(error)
                return ShowSnackBar("Ошибка")
            }
        }

    @Test
    fun retryRetainsDateAndDraftAndUsesServerResponse() =
        runTest {
            val attempts = mutableListOf<Weighing>()
            var day = first
            var failLoad = true
            val invalid = ErrorModel("Проверьте вес", "INVALID_WEIGHT")
            val response = Progress(740, 48, listOf(Weighing(first, 821)))
            val repository =
                object : ProgressRepository {
                    override suspend fun load(): Progress {
                        check(!failLoad)
                        return saved
                    }

                    override suspend fun save(measurement: Weighing): Progress {
                        attempts.add(measurement)
                        if (attempts.size == 1) throw invalid
                        return response
                    }
                }
            Dispatchers.setMain(StandardTestDispatcher(testScheduler))
            try {
                val model = ProgressViewModel(ProgressInteractor(repository), handler) { day }
                model.setActive(true)
                runCurrent()
                assertTrue(model.viewState.value.loadFailed)
                assertFalse(model.viewState.value.loading)
                failLoad = false
                model.load()
                runCurrent()
                assertFalse(model.viewState.value.loadFailed)
                model.edit("82,1")
                model.save()
                model.save()
                runCurrent()
                assertEquals(1, attempts.size)
                assertSame(invalid, errors.last())
                assertEquals(saved, model.viewState.value.progress)
                assertEquals("82,1", model.viewState.value.input)
                day = second
                model.save()
                runCurrent()
                assertEquals(listOf(Weighing(first, 821), Weighing(first, 821)), attempts)
                assertEquals("", model.viewState.value.input)
                assertEquals(second, model.viewState.value.today)
                assertEquals(response, model.viewState.value.progress)
            } finally {
                Dispatchers.resetMain()
            }
        }

    @Test
    fun lateReadCannotReplaceCurrentScreenAndResumingRefreshesHistory() =
        runTest {
            val requests = mutableListOf<Continuation<Progress>>()
            val repository =
                object : ProgressRepository {
                    override suspend fun load(): Progress = suspendCoroutine { requests.add(it) }

                    override suspend fun save(measurement: Weighing): Progress = error("Unexpected PUT")
                }
            Dispatchers.setMain(StandardTestDispatcher(testScheduler))
            try {
                val model = ProgressViewModel(ProgressInteractor(repository), handler) { first }
                model.setActive(true)
                runCurrent()
                model.setActive(false)
                model.setActive(true)
                runCurrent()
                requests[1].resume(saved)
                runCurrent()
                requests[0].resume(saved.copy(history = emptyList()))
                runCurrent()
                assertEquals(saved, model.viewState.value.progress)
                model.setActive(false)
                model.setActive(true)
                runCurrent()
                requests[2].resume(saved.copy(workouts = 50))
                runCurrent()
                assertEquals(
                    50,
                    model.viewState.value.progress
                        ?.workouts,
                )
                assertTrue(errors.isEmpty())
            } finally {
                Dispatchers.resetMain()
            }
        }

    @Test
    fun cancellationIsNotConvertedToFailure() =
        runTest {
            val repository =
                object : ProgressRepository {
                    override suspend fun load(): Progress = throw CancellationException()

                    override suspend fun save(measurement: Weighing): Progress = throw CancellationException()
                }
            val interactor = ProgressInteractor(repository)
            assertFailsWith<CancellationException> { interactor.load() }
            assertFailsWith<CancellationException> { interactor.save(Weighing(first, 824)) }
        }
}
