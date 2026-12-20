package ru.alexbur.fintess_manager

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSDataWritingAtomic
import platform.Foundation.NSDataWritingFileProtectionComplete
import platform.Foundation.NSFileManager
import platform.Foundation.NSNumber
import platform.Foundation.NSString
import platform.Foundation.NSURL
import platform.Foundation.NSURLIsExcludedFromBackupKey
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.NSUserDomainMask
import platform.Foundation.create
import platform.Foundation.dataUsingEncoding
import platform.Foundation.numberWithBool
import platform.Foundation.writeToURL
import platform.UIKit.UIDevice
import ru.alexbur.fintess_manager.common_presentation.mediators.SessionStorage

@OptIn(ExperimentalForeignApi::class)
internal class IosSessionStorage(
    root: NSURL = appSupportDirectory(),
    private val deviceId: String = checkNotNull(UIDevice.currentDevice.identifierForVendor?.UUIDString),
) : SessionStorage {
    private val directory = checkNotNull(root.URLByAppendingPathComponent("FitnessSession", isDirectory = true))
    private val file = checkNotNull(directory.URLByAppendingPathComponent("sessions.json"))
    private val files = NSFileManager.defaultManager

    init {
        check(files.createDirectoryAtURL(directory, withIntermediateDirectories = true, attributes = null, error = null))
        excludeFromBackup(directory)
    }

    override fun read(scope: String): String? = readSessions()[scope]

    override fun write(
        scope: String,
        value: String,
    ) {
        val record = LocalSessions(deviceId, readSessions() + (scope to value))
        val encoded = Json.encodeToString(record) as NSString
        val data = checkNotNull(encoded.dataUsingEncoding(NSUTF8StringEncoding))
        check(data.writeToURL(file, options = NSDataWritingAtomic or NSDataWritingFileProtectionComplete, error = null))
        // An atomic replacement may reset the resource key on the file.
        excludeFromBackup(file)
    }

    private fun readSessions(): Map<String, String> {
        if (!files.fileExistsAtPath(checkNotNull(file.path))) return emptyMap()
        val json = checkNotNull(NSString.create(contentsOfURL = file, encoding = NSUTF8StringEncoding, error = null))
        val record = Json.decodeFromString<LocalSessions>(json.toString())
        // The identifier stays on the device. Only the random installation UUID goes to the API.
        return if (record.deviceId == deviceId) record.sessions else emptyMap()
    }

    private fun excludeFromBackup(url: NSURL) {
        check(url.setResourceValue(NSNumber.numberWithBool(true), forKey = NSURLIsExcludedFromBackupKey, error = null))
    }
}

@Serializable
private data class LocalSessions(
    val deviceId: String,
    val sessions: Map<String, String>,
)

@OptIn(ExperimentalForeignApi::class)
private fun appSupportDirectory(): NSURL =
    checkNotNull(
        NSFileManager.defaultManager.URLForDirectory(
            NSApplicationSupportDirectory,
            NSUserDomainMask,
            null,
            true,
            null,
        ),
    )
