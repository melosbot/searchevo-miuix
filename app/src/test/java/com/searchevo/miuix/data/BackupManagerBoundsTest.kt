package com.searchevo.miuix.data

import android.net.Uri
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE)
@ConscryptMode(ConscryptMode.Mode.OFF)
class BackupManagerBoundsTest {

    private val app get() = RuntimeEnvironment.getApplication()

    @Test
    fun `rejects raw JSON larger than 4MB cleanly`() = runBlocking {
        val file = File.createTempFile("oversized_raw_", ".json", app.cacheDir)
        try {
            file.outputStream().use { out ->
                out.write("{\"pad\":\"".toByteArray())
                val chunk = ByteArray(64 * 1024) { 'a'.code.toByte() }
                repeat(66) { out.write(chunk) } // > 4.2MB
                out.write("\"}".toByteArray())
            }
            val (summary, restored) = BackupManager.importBackupFromUri(app, Uri.fromFile(file), UserSettings())
            assertFalse(summary.success)
            assertNull(restored)
            assertTrue(summary.errorMessage.contains("4 MB"))
        } finally {
            file.delete()
        }
    }

    @Test
    fun `rejects ZIP with excessive entries cleanly`() = runBlocking {
        val file = File.createTempFile("too_many_entries_", ".evoBak", app.cacheDir)
        try {
            ZipOutputStream(file.outputStream()).use { zos ->
                repeat(520) { idx ->
                    zos.putNextEntry(ZipEntry("files/icon/icon_$idx.png"))
                    zos.write(byteArrayOf(1))
                    zos.closeEntry()
                }
            }
            val (summary, restored) = BackupManager.importBackupFromUri(app, Uri.fromFile(file), UserSettings())
            assertFalse(summary.success)
            assertNull(restored)
            assertTrue(summary.errorMessage.contains("条目数过多"))
        } finally {
            file.delete()
        }
    }

    @Test
    fun `rejects ZIP bomb whose JSON entry exceeds 4MB uncompressed`() = runBlocking {
        val file = File.createTempFile("zip_bomb_", ".evoBak", app.cacheDir)
        try {
            ZipOutputStream(file.outputStream()).use { zos ->
                zos.putNextEntry(ZipEntry("miuix_settings.json"))
                val chunk = ByteArray(64 * 1024) { 'x'.code.toByte() }
                repeat(70) { zos.write(chunk) } // 4.5MB highly compressible zeros/x's
                zos.closeEntry()
            }
            val (summary, restored) = BackupManager.importBackupFromUri(app, Uri.fromFile(file), UserSettings())
            assertFalse(summary.success)
            assertNull(restored)
            assertTrue(summary.errorMessage.contains("过大"))
        } finally {
            file.delete()
        }
    }
}
