package pl.pum.topspot.data.repository

import android.net.Uri
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import pl.pum.topspot.data.local.PhotoStorage
import pl.pum.topspot.data.local.TopSpotDatabase
import pl.pum.topspot.data.local.entity.SpotEntity
import pl.pum.topspot.data.local.entity.SpotPhotoEntity
import pl.pum.topspot.data.local.entity.SpotWithPhotos
import pl.pum.topspot.data.model.SpotCategory

sealed interface PhotoItemInput {
    data class Existing(val relativePath: String) : PhotoItemInput
    data class NewUri(val uri: Uri) : PhotoItemInput
}

class SpotRepository(
    private val database: TopSpotDatabase,
    private val photoStorage: PhotoStorage
) {
    private val spotDao = database.spotDao()
    private val photoDao = database.spotPhotoDao()

    fun observeAllSpots(userId: Long): Flow<List<SpotWithPhotos>> =
        spotDao.observeAllSpotsWithPhotos(userId)

    fun observeFilteredSpots(
        userId: Long,
        favoritesOnly: Boolean,
        toppedOnly: Boolean,
        category: SpotCategory?,
        minLevel: Int,
        maxLevel: Int
    ): Flow<List<SpotWithPhotos>> = spotDao.observeFilteredSpots(
        userId = userId,
        favoritesOnly = favoritesOnly,
        toppedOnly = toppedOnly,
        category = category,
        minLevel = minLevel,
        maxLevel = maxLevel
    )

    fun observeSpot(spotId: Long, userId: Long): Flow<SpotWithPhotos?> =
        spotDao.observeSpotWithPhotos(spotId, userId)

    suspend fun getSpot(spotId: Long, userId: Long): SpotWithPhotos? = withContext(Dispatchers.IO) {
        spotDao.getSpotWithPhotos(spotId, userId)
    }

    fun observeSpotCount(userId: Long): Flow<Int> = spotDao.observeSpotCount(userId)

    fun observeTotalTops(userId: Long): Flow<Int> = spotDao.observeTotalTops(userId)


//   Tworzy lub aktualizuje punkt
    suspend fun saveSpot(
        existingSpotId: Long?,
        userId: Long,
        name: String,
        category: SpotCategory,
        latitude: Double,
        longitude: Double,
        gradeV: String,
        gradeFr: String,
        gradeLevel: Int,
        notes: String,
        photos: List<PhotoItemInput>
    ): Long = withContext(Dispatchers.IO) {
        require(name.isNotBlank()) { "Nazwa punktu nie może być pusta." }
        require(photos.size <= MAX_PHOTOS_PER_SPOT) { "Maksymalnie $MAX_PHOTOS_PER_SPOT zdjęcia na punkt." }

        val now = System.currentTimeMillis()
        val keptExistingPaths = photos.filterIsInstance<PhotoItemInput.Existing>().map { it.relativePath }.toSet()

        // Kompresujemy nowe zdjęcia poza transakcją bazy danych
        val resolvedPaths = photos.map { item ->
            when (item) {
                is PhotoItemInput.Existing -> item.relativePath
                is PhotoItemInput.NewUri -> photoStorage.saveCompressedPhoto(item.uri)
            }
        }

        val removedPaths = mutableListOf<String>()

        val savedSpotId = database.withTransaction {
            val spotId = if (existingSpotId == null || existingSpotId == 0L) {
                spotDao.insertSpot(
                    SpotEntity(
                        userId = userId,
                        name = name.trim(),
                        category = category,
                        latitude = latitude,
                        longitude = longitude,
                        gradeV = gradeV,
                        gradeFr = gradeFr,
                        gradeLevel = gradeLevel,
                        notes = notes.trim(),
                        attempts = 0,
                        tops = 0,
                        isFavorite = false,
                        createdAt = now,
                        updatedAt = now
                    )
                )
            } else {
                val current = spotDao.getSpotWithPhotos(existingSpotId, userId)?.spot
                    ?: throw IllegalStateException("Nie znaleziono punktu do edycji.")

                spotDao.updateSpot(
                    current.copy(
                        name = name.trim(),
                        category = category,
                        latitude = latitude,
                        longitude = longitude,
                        gradeV = gradeV,
                        gradeFr = gradeFr,
                        gradeLevel = gradeLevel,
                        notes = notes.trim(),
                        updatedAt = now
                    )
                )

                val oldPhotos = photoDao.getPhotosForSpot(existingSpotId)
                oldPhotos.forEach { old ->
                    if (old.localPath !in keptExistingPaths) {
                        removedPaths.add(old.localPath)
                    }
                }
                photoDao.deletePhotosForSpot(existingSpotId)
                existingSpotId
            }

            if (resolvedPaths.isNotEmpty()) {
                photoDao.insertPhotos(
                    resolvedPaths.mapIndexed { index, path ->
                        SpotPhotoEntity(
                            spotId = spotId,
                            localPath = path,
                            sortOrder = index,
                            createdAt = now
                        )
                    }
                )
            }

            spotId
        }

        // Po udanej transakcji czyścimy usunięte pliki .jpg z dysku
        if (removedPaths.isNotEmpty()) {
            photoStorage.deletePhotos(removedPaths)
        }

        savedSpotId
    }

    /**
     * Sprawdza, czy użytkownik ma już ten sam punkt (ta sama nazwa, kategoria i bliskie współrzędne GPS).
     */
    suspend fun findDuplicateSpot(spot: SpotEntity): SpotEntity? = withContext(Dispatchers.IO) {
        spotDao.findDuplicateSpot(
            userId = spot.userId,
            name = spot.name,
            category = spot.category,
            latitude = spot.latitude,
            longitude = spot.longitude
        )
    }

    /**
     * Szybki import punktu z kodu QR (oczywiście bez zdjęć).
     */
    suspend fun insertImportedSpot(spot: SpotEntity): Long = withContext(Dispatchers.IO) {
        spotDao.insertSpot(spot)
    }

    suspend fun deleteSpot(spotId: Long, userId: Long) = withContext(Dispatchers.IO) {
        val paths = photoDao.getPhotosForSpot(spotId).map { it.localPath }
        spotDao.deleteSpotById(spotId, userId)
        if (paths.isNotEmpty()) {
            photoStorage.deletePhotos(paths)
        }
    }

    suspend fun incrementAttempts(spotId: Long, userId: Long) = withContext(Dispatchers.IO) {
        spotDao.incrementAttempts(spotId, userId)
    }

    suspend fun decrementAttempts(spotId: Long, userId: Long) = withContext(Dispatchers.IO) {
        spotDao.decrementAttempts(spotId, userId)
    }

    suspend fun incrementTops(spotId: Long, userId: Long) = withContext(Dispatchers.IO) {
        spotDao.incrementTops(spotId, userId)
    }

    suspend fun decrementTops(spotId: Long, userId: Long) = withContext(Dispatchers.IO) {
        spotDao.decrementTops(spotId, userId)
    }

    suspend fun setFavorite(spotId: Long, userId: Long, isFavorite: Boolean) = withContext(Dispatchers.IO) {
        spotDao.setFavorite(spotId, userId, isFavorite)
    }

    companion object {
        const val MAX_PHOTOS_PER_SPOT = 3
    }
}
