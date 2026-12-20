package ru.alexbur.fintess_manager

import platform.Foundation.NSBundle
import ru.alexbur.fintess_manager.di.initKoinForEndpoint

fun iosInitKoin() {
    initKoinForEndpoint(NSBundle.mainBundle.objectForInfoDictionaryKey("FitnessApiEndpoint") as? String) {
        IosSessionStorage()
    }
}
