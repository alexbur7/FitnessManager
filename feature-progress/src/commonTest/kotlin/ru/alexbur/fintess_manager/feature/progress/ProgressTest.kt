package ru.alexbur.fintess_manager.feature.progress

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
import ru.alexbur.fintess_manager.core.DispatcherProvider
import ru.alexbur.fintess_manager.feature.progress.data.LocalProgressRepository
import ru.alexbur.fintess_manager.feature.progress.data.ProgressStore
import ru.alexbur.fintess_manager.feature.progress.domain.Progress
import ru.alexbur.fintess_manager.feature.progress.domain.ProgressInteractor
import ru.alexbur.fintess_manager.feature.progress.domain.Weighing
import ru.alexbur.fintess_manager.feature.progress.presentation.ProgressViewModel
import ru.alexbur.fintess_manager.feature.progress.presentation.chartSeries
import ru.alexbur.fintess_manager.feature.progress.presentation.formatDelta
import ru.alexbur.fintess_manager.feature.progress.presentation.parseTenths
import kotlin.test.*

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
    fun summaryAndSeriesUseOneMeasurementPerDay() {
        val history = Progress(null, 0, emptyList())
            .record(Weighing(second, 840))
            .record(Weighing(first, 836))
            .record(Weighing(second, 824))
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
        val single = empty.record(Weighing(first, 780))
        assertEquals(0.5f, chartSeries(single).points.single().x)
        val constant = single.record(Weighing(second, 780))
        assertTrue(chartSeries(constant).points.all { it.y == 0.5f })
        val withGoal = chartSeries(constant.copy(goalTenths = 750))
        assertTrue(withGoal.goal!! in 0f..1f)
        assertTrue(withGoal.goal > withGoal.points.last().y)
    }

    @Test
    fun saveSurvivesReopeningAndFailedWriteKeepsTheDraft() = runTest {
        val scheduler = StandardTestDispatcher(testScheduler)
        val dispatchers = object : DispatcherProvider {
            override fun io() = scheduler
            override fun main() = scheduler
            override fun default() = scheduler
        }
        val errors = object : FitnessManagerErrorHandler {
            override fun handleError(error: Throwable) = ShowSnackBar("Ошибка")
        }
        var encoded: String? = null
        var fail = true
        var writes = 0
        val store = object : ProgressStore {
            override fun read(): Progress? = encoded?.let { Json.decodeFromString<Progress>(it) }
            override fun write(progress: Progress) {
                check(!fail)
                writes++
                encoded = Json.encodeToString(progress)
            }
        }
        fun repository(day: LocalDate) = LocalProgressRepository(dispatchers, store) { day }
        Dispatchers.setMain(scheduler)
        try {
            val model = ProgressViewModel(ProgressInteractor(repository(first)), errors) { second }
            runCurrent()
            assertNull(model.viewState.value.progress)
            assertFalse(model.viewState.value.loading)
            fail = false
            model.load()
            runCurrent()
            val initial = model.viewState.value.progress!!
            assertEquals(824, initial.current)
            assertEquals(first, initial.history.last().date)
            fail = true
            model.edit("82,1")
            model.save()
            runCurrent()
            assertEquals(initial, model.viewState.value.progress)
            assertEquals("82,1", model.viewState.value.input)
            fail = false
            model.save()
            model.save()
            runCurrent()
            assertEquals(2, writes)
            assertEquals("", model.viewState.value.input)
            val restored = repository(second).load()
            assertEquals(821, restored.current)
            assertEquals(second, restored.history.last().date)
            assertEquals(model.viewState.value.progress, restored)
        } finally {
            Dispatchers.resetMain()
        }
    }
}
