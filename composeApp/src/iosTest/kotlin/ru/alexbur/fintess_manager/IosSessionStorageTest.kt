package ru.alexbur.fintess_manager

import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSFileManager
import platform.Foundation.NSNumber
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSURLIsExcludedFromBackupKey
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalForeignApi::class, ExperimentalUuidApi::class)
class IosSessionStorageTest {
    @Test
    fun protectedStoreSurvivesRelaunchAndRejectsDataFromAnotherDevice() {
        val root = NSURL.fileURLWithPath(NSTemporaryDirectory() + Uuid.random())
        val files = NSFileManager.defaultManager
        try {
            val name = "https://fitness.example.com/"
            val storage = IosSessionStorage(root, "device-a")
            storage.write(name, "first-session")
            storage.write(name, "updated-session")
            assertEquals("updated-session", IosSessionStorage(root, "device-a").read(name))
            assertNull(IosSessionStorage(root, "device-b").read(name))

            val directory = checkNotNull(root.URLByAppendingPathComponent("FitnessSession", isDirectory = true))
            val file = checkNotNull(directory.URLByAppendingPathComponent("sessions.json"))
            for (url in listOf(directory, file)) {
                val values = url.resourceValuesForKeys(listOf(NSURLIsExcludedFromBackupKey), error = null)
                assertEquals(true, (values?.get(NSURLIsExcludedFromBackupKey) as? NSNumber)?.boolValue)
            }
            assertTrue(files.removeItemAtURL(directory, error = null))
            assertNull(IosSessionStorage(root, "device-a").read(name))
        } finally {
            files.removeItemAtURL(root, error = null)
        }
    }
}
