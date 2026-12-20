package ru.alexbur.fintess_manager

import android.app.Application
import ru.alexbur.fintess_manager.di.initKoinForEndpoint

class FitnessManagerApp : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoinForEndpoint(getString(R.string.fitness_api_endpoint)) { AndroidSessionStorage(this) }
    }
}
