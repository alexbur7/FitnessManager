package ru.alexbur.fintess_manager.presentation.main

import androidx.lifecycle.ViewModel
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import ru.alexbur.fintess_manager.common_presentation.session.RoleProvider

internal class MainViewModel(
    private val provider: RoleProvider,
) : ViewModel() {
    val role = provider.role

    fun currentDate() = Clock.System.todayIn(TimeZone.of(provider.timeZone)).toString()
}
