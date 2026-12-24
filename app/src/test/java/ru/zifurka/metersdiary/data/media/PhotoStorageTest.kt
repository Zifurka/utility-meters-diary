package ru.zifurka.metersdiary.data.media

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream

/** Проверка сохранения фото в приватное хранилище приложения. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PhotoStorageTest {

    private val application: Application = ApplicationProvider.getApplicationContext()

    @Test
    fun bitmapFromCameraIsSavedToPrivateStorageAndDeleted() {
        val bitmap = Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.RED)
        }

        val path = PhotoStorage.saveBitmap(application, bitmap, prefix = "reading")
        assertNotNull(path)
        val file = File(path!!)
        assertTrue(file.exists())
        assertTrue(file.length() > 0)
        assertEquals("reading", file.name.substringBefore("_"))
        assertTrue(file.canonicalPath.startsWith(application.filesDir.canonicalPath + File.separator))

        PhotoStorage.delete(path)
        assertFalse(file.exists())
        PhotoStorage.delete(null)
        PhotoStorage.delete("")
    }

    @Test
    fun chosenImageUriIsCopiedToPrivateStorage() {
        val source = File(application.cacheDir, "chosen_source.jpg")
        val bitmap = Bitmap.createBitmap(6, 6, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.BLUE)
        }
        FileOutputStream(source).use { output ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 95, output)
        }
        assertTrue(source.length() > 0)

        val copiedPath = PhotoStorage.copyFromUri(application, Uri.fromFile(source), prefix = "meter")
        assertNotNull(copiedPath)
        val copied = File(copiedPath!!)
        assertTrue(copied.exists())
        assertEquals("meter", copied.name.substringBefore("_"))
        assertTrue(copied.canonicalPath.startsWith(application.filesDir.canonicalPath + File.separator))
        assertArrayEquals(source.readBytes(), copied.readBytes())

        PhotoStorage.delete(copiedPath)
        source.delete()
    }
}
