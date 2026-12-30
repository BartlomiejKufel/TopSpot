package pl.pum.topspot.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max

/**
 * Obsługa lokalnego zapisu i kompresji zdjęć punktów (maks. 3 na skałę) w filesDir.
 */
class PhotoStorage(private val context: Context) {

    private val photosDir: File
        get() = File(context.filesDir, PHOTOS_FOLDER).apply { mkdirs() }

    private val cameraTempDir: File
        get() = File(context.cacheDir, CAMERA_TEMP_FOLDER).apply { mkdirs() }

    /**
     * Tworzy tymczasowy plik i Uri przez FileProvider dla aparatu systemowego.
     */
    fun createTempCameraUri(): Uri {
        val tempFile = File(cameraTempDir, "capture_${System.currentTimeMillis()}_${UUID.randomUUID()}.jpg")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            tempFile
        )
    }

    /**
     * Zwraca obiekt File dla ścieżki względnej zapisanej w Room.
     */
    fun resolveFile(relativePath: String): File = File(context.filesDir, relativePath)

    /**
     * Kompresuje zdjęcie z Uri (aparat lub galeria), poprawia rotację EXIF i zapisuje w filesDir.
     * Zwraca ścieżkę względną do zapisania w tabeli `spot_photos`.
     */
    suspend fun saveCompressedPhoto(sourceUri: Uri): String = withContext(Dispatchers.IO) {
        val decoded = decodeSampledBitmap(sourceUri)
            ?: throw IllegalStateException("Nie udało się odczytać zdjęcia.")
        val rotated = applyExifOrientation(sourceUri, decoded)
        val scaled = scaleDownIfNeeded(rotated, MAX_DIMENSION_PX)

        val fileName = "spot_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}.jpg"
        val destFile = File(photosDir, fileName)
        FileOutputStream(destFile).use { out ->
            scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
        }

        if (scaled !== rotated) scaled.recycle()
        if (rotated !== decoded) rotated.recycle()
        decoded.recycle()

        "$PHOTOS_FOLDER/$fileName"
    }

    suspend fun deletePhoto(relativePath: String) = withContext(Dispatchers.IO) {
        val file = resolveFile(relativePath)
        if (file.exists()) {
            file.delete()
        }
    }

    suspend fun deletePhotos(relativePaths: List<String>) = withContext(Dispatchers.IO) {
        relativePaths.forEach { path ->
            val file = resolveFile(path)
            if (file.exists()) {
                file.delete()
            }
        }
    }

    private fun decodeSampledBitmap(uri: Uri): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        } ?: return null

        val options = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, MAX_DIMENSION_PX)
        }
        return context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, options)
        }
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var inSampleSize = 1
        val largest = max(width, height)
        if (largest > maxDim) {
            val half = largest / 2
            while (half / inSampleSize >= maxDim) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }

    private fun applyExifOrientation(uri: Uri, bitmap: Bitmap): Bitmap {
        val orientation = try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        } catch (_: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            else -> return bitmap
        }

        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val largest = max(bitmap.width, bitmap.height)
        if (largest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / largest.toFloat()
        val targetWidth = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val targetHeight = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetWidth, targetHeight, true)
    }

    companion object {
        private const val PHOTOS_FOLDER = "spot_photos"
        private const val CAMERA_TEMP_FOLDER = "camera_temp"
        private const val MAX_DIMENSION_PX = 1280
        private const val JPEG_QUALITY = 80
    }
}
