package pl.pum.topspot.data.local

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import pl.pum.topspot.data.local.entity.SpotEntity
import pl.pum.topspot.data.local.entity.SpotPhotoEntity
import pl.pum.topspot.data.model.GradeConverter
import pl.pum.topspot.data.model.SpotCategory
import pl.pum.topspot.data.repository.SpotRepository
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class BackupExportResult(
    val spotCount: Int,
    val photoCount: Int
)

data class BackupImportResult(
    val importedSpots: Int,
    val skippedDuplicates: Int,
    val importedPhotos: Int
)

/**
 * Pełny eksport i import kopii zapasowej wszystkich punktów użytkownika wraz ze zdjęciami (.zip).
 * Korzysta wyłącznie z wbudowanych klas Androida/Javy (org.json + java.util.zip).
 */
class BackupManager(
    private val context: Context,
    private val database: TopSpotDatabase,
    private val photoStorage: PhotoStorage
) {
    private val spotDao = database.spotDao()
    private val photoDao = database.spotPhotoDao()

    suspend fun exportBackup(userId: Long, targetUri: Uri): BackupExportResult =
        withContext(Dispatchers.IO) {
            val allSpots = spotDao.getAllSpotsWithPhotos(userId)
            val spotsArray = JSONArray()
            val photosToZip = mutableListOf<Pair<String, File>>()

            allSpots.forEachIndexed { spotIndex, item ->
                val spot = item.spot
                val photoEntryNames = JSONArray()

                item.sortedPhotos
                    .take(SpotRepository.MAX_PHOTOS_PER_SPOT)
                    .forEachIndexed { photoIndex, photo ->
                        val file = photoStorage.resolveFile(photo.localPath)
                        if (file.exists()) {
                            val zipEntryName = "$PHOTOS_DIR/spot_${spotIndex}_${photoIndex}.jpg"
                            photoEntryNames.put(zipEntryName)
                            photosToZip.add(zipEntryName to file)
                        }
                    }

                val spotJson = JSONObject().apply {
                    put("name", spot.name)
                    put("category", spot.category.name)
                    put("lat", spot.latitude)
                    put("lng", spot.longitude)
                    put("gradeV", spot.gradeV)
                    put("gradeFr", spot.gradeFr)
                    put("gradeLevel", spot.gradeLevel)
                    put("notes", spot.notes)
                    put("attempts", spot.attempts)
                    put("tops", spot.tops)
                    put("isFavorite", spot.isFavorite)
                    put("createdAt", spot.createdAt)
                    put("updatedAt", spot.updatedAt)
                    put("photos", photoEntryNames)
                }
                spotsArray.put(spotJson)
            }

            val rootJson = JSONObject().apply {
                put("t", BACKUP_TYPE_TAG)
                put("v", BACKUP_VERSION)
                put("exportedAt", System.currentTimeMillis())
                put("spots", spotsArray)
            }

            val outputStream = context.contentResolver.openOutputStream(targetUri)
                ?: throw IllegalStateException("Nie udało się otworzyć pliku do zapisu.")

            ZipOutputStream(outputStream).use { zipOut ->
                zipOut.putNextEntry(ZipEntry(MANIFEST_NAME))
                zipOut.write(rootJson.toString().toByteArray(Charsets.UTF_8))
                zipOut.closeEntry()

                photosToZip.forEach { (entryName, file) ->
                    zipOut.putNextEntry(ZipEntry(entryName))
                    FileInputStream(file).use { input ->
                        input.copyTo(zipOut)
                    }
                    zipOut.closeEntry()
                }
            }

            BackupExportResult(
                spotCount = allSpots.size,
                photoCount = photosToZip.size
            )
        }

    suspend fun importBackup(userId: Long, sourceUri: Uri): BackupImportResult =
        withContext(Dispatchers.IO) {
            val tempDir = File(context.cacheDir, "backup_import_${UUID.randomUUID()}").apply { mkdirs() }
            try {
                val inputStream = context.contentResolver.openInputStream(sourceUri)
                    ?: throw IllegalStateException("Nie udało się otworzyć wybranego pliku.")

                var manifestText: String? = null
                val extractedPhotos = mutableMapOf<String, File>()

                ZipInputStream(inputStream).use { zipIn ->
                    var entry = zipIn.nextEntry
                    while (entry != null) {
                        if (!entry.isDirectory) {
                            val normalizedName = entry.name.replace('\\', '/')
                            // Zabezpieczenie przed path traversal (zip slip)
                            if (normalizedName.contains("..")) {
                                throw IllegalStateException("Nieprawidłowa struktura archiwum ZIP.")
                            }

                            if (normalizedName == MANIFEST_NAME) {
                                manifestText = zipIn.readBytes().toString(Charsets.UTF_8)
                            } else if (normalizedName.startsWith("$PHOTOS_DIR/")) {
                                val outFile = File(tempDir, normalizedName.substringAfterLast('/'))
                                FileOutputStream(outFile).use { out ->
                                    zipIn.copyTo(out)
                                }
                                extractedPhotos[normalizedName] = outFile
                            }
                        }
                        zipIn.closeEntry()
                        entry = zipIn.nextEntry
                    }
                }

                val jsonText = manifestText
                    ?: throw IllegalStateException("Plik ZIP nie jest kopią zapasową TopSpot (brak $MANIFEST_NAME).")

                val rootJson = JSONObject(jsonText)
                if (rootJson.optString("t") != BACKUP_TYPE_TAG || rootJson.optInt("v", -1) != BACKUP_VERSION) {
                    throw IllegalStateException("Nieprawidłowy format lub wersja kopii zapasowej.")
                }

                val spotsArray = rootJson.optJSONArray("spots") ?: JSONArray()
                val destPhotosDir = File(context.filesDir, "spot_photos").apply { mkdirs() }

                var importedSpots = 0
                var skippedDuplicates = 0
                var importedPhotos = 0

                for (i in 0 until spotsArray.length()) {
                    val obj = spotsArray.optJSONObject(i) ?: continue
                    val name = obj.optString("name").trim()
                    if (name.isEmpty()) continue

                    val category = try {
                        SpotCategory.valueOf(obj.optString("category"))
                    } catch (_: Exception) {
                        SpotCategory.BOULDER
                    }

                    val lat = obj.optDouble("lat", Double.NaN)
                    val lng = obj.optDouble("lng", Double.NaN)
                    if (lat.isNaN() || lng.isNaN()) continue

                    val rawGradeV = obj.optString("gradeV", "VB").trim()
                    val rawGradeFr = obj.optString("gradeFr", "").trim()
                    val entry = GradeConverter.entryForVScale(rawGradeV)
                        ?: GradeConverter.entryForLevel(obj.optInt("gradeLevel", 0))
                    val validatedFr = if (GradeConverter.isValidFrench(rawGradeFr, category)) {
                        rawGradeFr
                    } else {
                        GradeConverter.vToDefaultFrench(entry.vScale, category)
                    }

                    val candidate = SpotEntity(
                        userId = userId,
                        name = name,
                        category = category,
                        latitude = lat,
                        longitude = lng,
                        gradeV = entry.vScale,
                        gradeFr = validatedFr,
                        gradeLevel = entry.level,
                        notes = obj.optString("notes", ""),
                        attempts = obj.optInt("attempts", 0).coerceAtLeast(0),
                        tops = obj.optInt("tops", 0).coerceAtLeast(0),
                        isFavorite = obj.optBoolean("isFavorite", false),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                        updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                    )

                    val duplicate = spotDao.findDuplicateSpot(
                        userId = userId,
                        name = candidate.name,
                        category = candidate.category,
                        latitude = candidate.latitude,
                        longitude = candidate.longitude
                    )
                    if (duplicate != null) {
                        skippedDuplicates++
                        continue
                    }

                    val photoNames = obj.optJSONArray("photos") ?: JSONArray()
                    val copiedRelativePaths = mutableListOf<String>()

                    for (p in 0 until minOf(photoNames.length(), SpotRepository.MAX_PHOTOS_PER_SPOT)) {
                        val zipEntryName = photoNames.optString(p)
                        val extractedFile = extractedPhotos[zipEntryName] ?: continue
                        if (!extractedFile.exists()) continue

                        val newFileName = "spot_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}.jpg"
                        val destFile = File(destPhotosDir, newFileName)
                        extractedFile.copyTo(destFile, overwrite = true)
                        copiedRelativePaths.add("spot_photos/$newFileName")
                    }

                    database.withTransaction {
                        val insertedId = spotDao.insertSpot(candidate)
                        if (copiedRelativePaths.isNotEmpty()) {
                            photoDao.insertPhotos(
                                copiedRelativePaths.mapIndexed { index, path ->
                                    SpotPhotoEntity(
                                        spotId = insertedId,
                                        localPath = path,
                                        sortOrder = index,
                                        createdAt = candidate.createdAt
                                    )
                                }
                            )
                        }
                    }

                    importedSpots++
                    importedPhotos += copiedRelativePaths.size
                }

                BackupImportResult(
                    importedSpots = importedSpots,
                    skippedDuplicates = skippedDuplicates,
                    importedPhotos = importedPhotos
                )
            } finally {
                tempDir.deleteRecursively()
            }
        }

    companion object {
        private const val BACKUP_TYPE_TAG = "topspot_backup"
        private const val BACKUP_VERSION = 1
        private const val MANIFEST_NAME = "spots.json"
        private const val PHOTOS_DIR = "photos"
    }
}
