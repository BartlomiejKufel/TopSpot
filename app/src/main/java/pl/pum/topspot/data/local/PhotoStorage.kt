package pl.pum.topspot.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max

/**
 * Obsługa lokalnego zapisu i kompresji zdjęć punktów w filesDir
 */
class PhotoStorage(private val context: Context) {

    private val photosDir: File
        get() = File(context.filesDir, PHOTOS_FOLDER).apply { mkdirs() }

    private val cameraTempDir: File
        get() = File(context.cacheDir, CAMERA_TEMP_FOLDER).apply { mkdirs() }

    /**
     * Tworzy tymczasowy plik i Uri przez FileProvider dla aparatu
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
     * Zwraca obiekt File dla ścieżki zapisanej w Room
     */
    fun resolveFile(relativePath: String): File = File(context.filesDir, relativePath)

    /**
     * Kompresuje zdjęcie z aparatu lub galerii i zapisuje w filesDir.
     * Zwraca ścieżkę do zapisania w tabeli `spot_photos`.
     */
    suspend fun saveCompressedPhoto(sourceUri: Uri): String = withContext(Dispatchers.IO) {
        val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            decodeWithImageDecoder(sourceUri)
        } else {
            decodeLegacyFromBytes(sourceUri)
        } ?: throw IllegalStateException("Nie udało się odczytać zdjęcia.")

        val softwareBitmap = if (bitmap.config == Bitmap.Config.HARDWARE) {
            bitmap.copy(Bitmap.Config.ARGB_8888, false).also { bitmap.recycle() }
        } else {
            bitmap
        }

        val scaled = scaleDownIfNeeded(softwareBitmap, MAX_DIMENSION_PX)

        val fileName = "spot_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}.jpg"
        val destFile = File(photosDir, fileName)
        FileOutputStream(destFile).use { out ->
            val saved = scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
            if (!saved) {
                throw IllegalStateException("Nie udało się zapisać skompresowanego zdjęcia.")
            }
        }

        if (scaled !== softwareBitmap) scaled.recycle()
        softwareBitmap.recycle()

        if (sourceUri.authority == "${context.packageName}.fileprovider") {
            try {
                context.contentResolver.delete(sourceUri, null, null)
            } catch (_: Exception) {
                // ignore
            }
        }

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

    private fun decodeWithImageDecoder(uri: Uri): Bitmap? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return null
        return try {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val width = info.size.width
                val height = info.size.height
                val largest = max(width, height)
                if (largest > MAX_DIMENSION_PX) {
                    val ratio = MAX_DIMENSION_PX.toFloat() / largest.toFloat()
                    decoder.setTargetSize(
                        (width * ratio).toInt().coerceAtLeast(1),
                        (height * ratio).toInt().coerceAtLeast(1)
                    )
                }
            }
        } catch (_: Exception) {
            decodeLegacyFromBytes(uri)
        }
    }

    private fun decodeLegacyFromBytes(uri: Uri): Bitmap? {
        val bytes = try {
            context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        } catch (_: Exception) {
            null
        } ?: return null

        if (bytes.isEmpty()) return null

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)

        val options = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, MAX_DIMENSION_PX)
        }

        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options) ?: return null
        val rotated = applyExifOrientation(bytes, decoded)
        if (rotated !== decoded) decoded.recycle()

        return rotated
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

    private fun applyExifOrientation(bytes: ByteArray, bitmap: Bitmap): Bitmap {
        val orientation = try {
            ByteArrayInputStream(bytes).use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            }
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
