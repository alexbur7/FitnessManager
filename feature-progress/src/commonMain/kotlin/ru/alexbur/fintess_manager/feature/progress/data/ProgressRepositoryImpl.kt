package ru.alexbur.fintess_manager.feature.progress.data

import kotlinx.coroutines.withContext
import ru.alexbur.fintess_manager.core.DispatcherProvider
import ru.alexbur.fintess_manager.feature.progress.domain.Progress
import ru.alexbur.fintess_manager.feature.progress.domain.ProgressRepository
import ru.alexbur.fintess_manager.feature.progress.domain.Weighing

internal class ProgressRepositoryImpl(
    private val api: ProgressApi,
    private val mapper: ProgressMapper,
    private val dispatcherProvider: DispatcherProvider,
) : ProgressRepository {
    override suspend fun load(): Progress =
        withContext(dispatcherProvider.io()) {
            mapper.map(api.getProgress())
        }

    override suspend fun save(measurement: Weighing): Progress =
        withContext(dispatcherProvider.io()) {
            val response = api.putWeight(measurement.date.toString(), WeightRequest(measurement.tenths))
            mapper.map(response)
        }
}
