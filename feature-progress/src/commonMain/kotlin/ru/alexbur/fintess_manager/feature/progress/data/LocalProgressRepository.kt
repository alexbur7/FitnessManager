package ru.alexbur.fintess_manager.feature.progress.data

import com.russhwolf.settings.Settings
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import ru.alexbur.fintess_manager.core.DispatcherProvider
import ru.alexbur.fintess_manager.feature.progress.domain.Progress
import ru.alexbur.fintess_manager.feature.progress.domain.ProgressRepository
import ru.alexbur.fintess_manager.feature.progress.domain.Weighing

internal class LocalProgressRepository(
    private val dispatcherProvider: DispatcherProvider,
    private val store: ProgressStore,
    private val today: () -> LocalDate,
) : ProgressRepository {
    private val mutex = Mutex()

    override suspend fun load(): Progress = withContext(dispatcherProvider.io()) {
        mutex.withLock { readOrCreate() }
    }

    override suspend fun save(measurement: Weighing): Progress = withContext(dispatcherProvider.io()) {
        mutex.withLock { readOrCreate().record(measurement).also(store::write) }
    }

    private fun readOrCreate(): Progress {
        store.read()?.let { return it }
        // Сохраняем один раз, чтобы даты демо-истории не сдвигались при запуске.
        val day = today()
        return Progress(
            goalTenths = 750,
            workouts = 47,
            history = listOf(
                Weighing(day.minus(6, DateTimeUnit.DAY), 836),
                Weighing(day.minus(3, DateTimeUnit.DAY), 830),
                Weighing(day, 824),
            ),
        ).also(store::write)
    }
}

internal interface ProgressStore {
    fun read(): Progress?
    fun write(progress: Progress)
}

internal class SettingsProgressStore : ProgressStore {
    private val settings by lazy { Settings() }
    private val key = "progress.demo.v1"

    override fun read(): Progress? = settings.getStringOrNull(key)?.let { Json.decodeFromString<Progress>(it) }

    override fun write(progress: Progress) {
        settings.putString(key, Json.encodeToString(progress))
    }
}
