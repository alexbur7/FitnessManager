package ru.alexbur.fintess_manager.feature.progress.data

import kotlinx.datetime.LocalDate
import ru.alexbur.fintess_manager.feature.progress.domain.Progress
import ru.alexbur.fintess_manager.feature.progress.domain.Weighing

internal class ProgressMapper {
    fun map(response: ProgressResponse): Progress {
        require(response.workouts >= 0)
        require(response.goalTenths == null || response.goalTenths in 1..9999)
        val history =
            response.history
                .map {
                    require(it.tenths in 1..9999)
                    Weighing(LocalDate.parse(it.date), it.tenths)
                }.sortedBy { it.date }
        require(history.zipWithNext().none { (earlier, later) -> earlier.date == later.date })
        return Progress(response.goalTenths, response.workouts, history)
    }
}
