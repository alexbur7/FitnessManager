package ru.alexbur.fintess_manager.feature.calendar.presentation

import kotlinx.datetime.LocalDate

// Обе операции выполняются на главном потоке. Дату забирает только видимый календарь.
internal class CalendarSelection {
    private var pending: LocalDate? = null

    fun show(date: LocalDate) {
        pending = date
    }

    fun take(): LocalDate? = pending.also { pending = null }
}
