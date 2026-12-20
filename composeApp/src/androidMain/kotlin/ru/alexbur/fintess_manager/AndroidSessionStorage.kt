package ru.alexbur.fintess_manager

import android.content.Context
import android.util.AtomicFile
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import ru.alexbur.fintess_manager.common_presentation.mediators.SessionStorage
import java.io.File
import java.io.FileNotFoundException

internal class AndroidSessionStorage(
    context: Context,
) : SessionStorage {
    private val file = AtomicFile(File(context.noBackupFilesDir, "fitness-sessions.json"))

    @Synchronized
    override fun read(scope: String): String? = readSessions()[scope]

    @Synchronized
    override fun write(
        scope: String,
        value: String,
    ) {
        val bytes = Json.encodeToString(readSessions() + (scope to value)).encodeToByteArray()
        val stream = file.startWrite()
        try {
            stream.write(bytes)
            file.finishWrite(stream)
        } catch (error: Exception) {
            file.failWrite(stream)
            throw error
        }
    }

    private fun readSessions(): Map<String, String> =
        try {
            Json.decodeFromString(file.readFully().decodeToString())
        } catch (_: FileNotFoundException) {
            emptyMap()
        }
}
