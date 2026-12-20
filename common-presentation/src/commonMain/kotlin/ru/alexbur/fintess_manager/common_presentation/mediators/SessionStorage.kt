package ru.alexbur.fintess_manager.common_presentation.mediators

/** Stores a complete session in storage that is local to this installation. */
interface SessionStorage {
    fun read(scope: String): String?

    fun write(
        scope: String,
        value: String,
    )
}
