package ru.alexbur.fintess_manager.feature.progress.domain

import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable
import ru.alexbur.fintess_manager.core.utils.safeRunCatching

// В десятых долях килограмма, чтобы 83,6 − 82,4 давало ровно 1,2.
@Serializable
internal data class Weighing(val date: LocalDate, val tenths: Int)

@Serializable
internal data class Progress(
    val goalTenths: Int?,
    val workouts: Int,
    val history: List<Weighing>,
) {
    val start get() = history.firstOrNull()?.tenths
    val current get() = history.lastOrNull()?.tenths
    val minimum get() = history.minOfOrNull { it.tenths }
    val delta get() = if (history.isEmpty()) null else history.last().tenths - history.first().tenths

    fun record(measurement: Weighing): Progress {
        val others = history.filterNot { it.date == measurement.date }
        return copy(history = (others + measurement).sortedBy { it.date })
    }
}

internal interface ProgressRepository {
    suspend fun load(): Progress
    suspend fun save(measurement: Weighing): Progress
}

internal class ProgressInteractor(private val repository: ProgressRepository) {
    suspend fun load() = safeRunCatching { repository.load() }

    suspend fun save(measurement: Weighing) = safeRunCatching { repository.save(measurement) }
}
