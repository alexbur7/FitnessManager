package ru.alexbur.fintess_manager.feature.calendar.presentation

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.datetime.LocalDate

// Результат формы должен дождаться восстановления календаря при возврате из № 07.
internal class CalendarSelection {
    private val results = Channel<LocalDate>(Channel.CONFLATED)
    val dates = results.receiveAsFlow()

    fun show(date: LocalDate) {
        results.trySend(date)
    }
}
