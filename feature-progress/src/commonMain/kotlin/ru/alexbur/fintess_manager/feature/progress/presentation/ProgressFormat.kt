package ru.alexbur.fintess_manager.feature.progress.presentation

import kotlinx.datetime.LocalDate
import kotlin.math.abs

private val weightPattern = Regex("[0-9]{1,3}([.,][0-9])?")

internal fun parseTenths(input: String): Int? {
    val value = input.trim().replace(',', '.')
    if (!weightPattern.matches(value)) return null
    val whole = value.substringBefore('.').toInt()
    val fraction = value.substringAfter('.', "0").toInt()
    return (whole * 10 + fraction).takeIf { it > 0 }
}

internal fun formatWeight(value: Int?): String = if (value == null) "—" else "${value / 10}.${value % 10}"

internal fun kilograms(value: Int?): String = if (value == null) "—" else "${formatWeight(value)} кг"

internal fun formatDelta(value: Int): String {
    val sign =
        when {
            value < 0 -> "↓ −"
            value > 0 -> "↑ +"
            else -> ""
        }
    return sign + kilograms(abs(value))
}

private val days = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
private val months =
    listOf(
        "января",
        "февраля",
        "марта",
        "апреля",
        "мая",
        "июня",
        "июля",
        "августа",
        "сентября",
        "октября",
        "ноября",
        "декабря",
    )

internal fun dateLabel(
    date: LocalDate,
    today: LocalDate,
): String {
    if (date == today) return "Сегодня"
    val year = if (date.year == today.year) "" else " ${date.year}"
    return "${days[date.dayOfWeek.ordinal]}, ${date.dayOfMonth} ${months[date.monthNumber - 1]}$year"
}
