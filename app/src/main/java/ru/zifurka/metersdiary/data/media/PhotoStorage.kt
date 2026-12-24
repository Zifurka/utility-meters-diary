package ru.zifurka.metersdiary.data.media

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Хранение фотографий счётчиков и показаний в приватной папке приложения
 * `filesDir/photos`. Приложение не запрашивает доступ ко всей галерее:
 * выбранное пользователем фото копируется в приватное хранилище.
 */
object PhotoStorage {

    private const val PHOTO_DIR = "photos"
    private const val JPEG_QUALITY = 90

    fun photoDirectory(context: Context): File =
        File(context.filesDir, PHOTO_DIR).apply { mkdirs() }

    /** Сохраняет снимок с камеры (Bitmap) в JPEG и возвращает абсолютный путь. */
    fun saveBitmap(context: Context, bitmap: Bitmap, prefix: String = "photo"): String? =
        runCatching {
            val file = File(photoDirectory(context), "${prefix}_${UUID.randomUUID()}.jpg")
            FileOutputStream(file).use { output ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, output)
            }
            file.absolutePath
        }.getOrNull()

    /** Копирует выбранное через Photo Picker изображение в приватное хранилище. */
    fun copyFromUri(context: Context, uri: Uri, prefix: String = "photo"): String? =
        runCatching {
            val file = File(photoDirectory(context), "${prefix}_${UUID.randomUUID()}.jpg")
            val input = context.contentResolver.openInputStream(uri)
                ?: return@runCatching null
            input.use { source ->
                FileOutputStream(file).use { output ->
                    source.copyTo(output)
                }
            }
            if (file.length() == 0L) {
                file.delete()
                null
            } else {
                file.absolutePath
            }
        }.getOrNull()

    fun delete(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching { File(path).delete() }
    }
}
