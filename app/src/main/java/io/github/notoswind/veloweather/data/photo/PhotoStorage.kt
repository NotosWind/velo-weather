package io.github.notoswind.veloweather.data.photo

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.core.graphics.scale
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.util.UUID

/**
 * Хранит фотографии транспорта во внутренней памяти приложения.
 *
 * Приложение получает только те снимки, которые выбрал пользователь, и сохраняет
 * их уменьшенную копию. Доступ к галерее для этого не нужен.
 */
class PhotoStorage(private val context: Context) {

    private val photosDir get() = File(context.filesDir, "photos").apply { mkdirs() }
    private val cameraDir get() = File(context.cacheDir, "camera").apply { mkdirs() }

    fun file(name: String): File = File(photosDir, name)

    /** Создаёт временный файл, в который камера запишет снимок. */
    fun createCameraUri(): Uri {
        val file = File(cameraDir, "${UUID.randomUUID()}.jpg")
        return FileProvider.getUriForFile(context, "${context.packageName}.files", file)
    }

    /** Сохраняет уменьшенную копию снимка. Возвращает имя файла или null, если это не картинка. */
    suspend fun import(uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val bitmap = decode(uri) ?: return@withContext null
            val name = "${UUID.randomUUID()}.jpg"
            file(name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, QUALITY, it) }
            name
        } catch (_: IOException) {
            null
        } catch (_: SecurityException) {
            // Доступ к снимку уже отозван.
            null
        }
    }

    suspend fun delete(name: String) = withContext(Dispatchers.IO) {
        file(name).delete()
        Unit
    }

    fun clearCameraFiles() {
        cameraDir.listFiles()?.forEach { it.delete() }
    }

    /**
     * Удаляет снимки, которых нет в [usedNames]: они остаются, если закрыть форму без сохранения.
     * Свежие файлы не трогает, форма с ними может быть ещё открыта.
     */
    suspend fun deleteUnused(usedNames: Set<String>) = withContext(Dispatchers.IO) {
        val border = System.currentTimeMillis() - UNUSED_AGE_MILLIS
        photosDir.listFiles()
            ?.filter { it.name !in usedNames && it.lastModified() < border }
            ?.forEach { it.delete() }
        Unit
    }

    private fun decode(uri: Uri): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        open(uri) { BitmapFactory.decodeStream(it, null, bounds) }
        val longSide = maxOf(bounds.outWidth, bounds.outHeight)
        if (longSide <= 0) return null

        // Сразу читаем снимок уменьшенным, чтобы большая фотография не заняла всю память.
        val options = BitmapFactory.Options().apply {
            inSampleSize = Integer.highestOneBit((longSide / MAX_SIDE).coerceAtLeast(1))
        }
        val bitmap = open(uri) { BitmapFactory.decodeStream(it, null, options) } ?: return null
        return rotate(fit(bitmap), rotationOf(uri))
    }

    private fun fit(bitmap: Bitmap): Bitmap {
        val ratio = MAX_SIDE.toFloat() / maxOf(bitmap.width, bitmap.height)
        if (ratio >= 1) return bitmap
        return bitmap.scale(
            (bitmap.width * ratio).toInt().coerceAtLeast(1),
            (bitmap.height * ratio).toInt().coerceAtLeast(1),
        )
    }

    /** Камеры часто сохраняют снимок боком и записывают поворот отдельно. */
    private fun rotationOf(uri: Uri): Int = open(uri) { ExifInterface(it).rotationDegrees } ?: 0

    private fun rotate(bitmap: Bitmap, degrees: Int): Bitmap {
        if (degrees == 0) return bitmap
        val matrix = Matrix().apply { postRotate(degrees.toFloat()) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun <T> open(uri: Uri, block: (InputStream) -> T): T? =
        context.contentResolver.openInputStream(uri)?.use(block)

    private companion object {
        const val MAX_SIDE = 1600
        const val QUALITY = 85
        const val UNUSED_AGE_MILLIS = 24 * 60 * 60 * 1000L
    }
}
