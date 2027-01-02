package pl.pum.topspot.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import pl.pum.topspot.data.local.entity.SpotEntity
import pl.pum.topspot.data.local.entity.SpotWithPhotos
import pl.pum.topspot.data.model.SpotCategory

@Dao
interface SpotDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSpot(spot: SpotEntity): Long

    @Query(
        """
        SELECT * FROM spots
        WHERE user_id = :userId
          AND name = :name COLLATE NOCASE
          AND category = :category
          AND ABS(latitude - :latitude) < :coordTolerance
          AND ABS(longitude - :longitude) < :coordTolerance
        LIMIT 1
        """
    )
    suspend fun findDuplicateSpot(
        userId: Long,
        name: String,
        category: SpotCategory,
        latitude: Double,
        longitude: Double,
        coordTolerance: Double = 0.0001
    ): SpotEntity?

    @Update
    suspend fun updateSpot(spot: SpotEntity)

    @Query("DELETE FROM spots WHERE id = :spotId AND user_id = :userId")
    suspend fun deleteSpotById(spotId: Long, userId: Long)

    @Transaction
    @Query("SELECT * FROM spots WHERE user_id = :userId ORDER BY updated_at DESC")
    fun observeAllSpotsWithPhotos(userId: Long): Flow<List<SpotWithPhotos>>

    @Transaction
    @Query("SELECT * FROM spots WHERE user_id = :userId ORDER BY created_at ASC")
    suspend fun getAllSpotsWithPhotos(userId: Long): List<SpotWithPhotos>

    @Transaction
    @Query(
        """
        SELECT * FROM spots
        WHERE user_id = :userId
          AND (:favoritesOnly = 0 OR is_favorite = 1)
          AND (:toppedOnly = 0 OR tops >= 1)
          AND (:category IS NULL OR category = :category)
          AND grade_level BETWEEN :minLevel AND :maxLevel
        ORDER BY updated_at DESC
        """
    )
    fun observeFilteredSpots(
        userId: Long,
        favoritesOnly: Boolean,
        toppedOnly: Boolean,
        category: SpotCategory?,
        minLevel: Int,
        maxLevel: Int
    ): Flow<List<SpotWithPhotos>>

    @Transaction
    @Query("SELECT * FROM spots WHERE id = :spotId AND user_id = :userId LIMIT 1")
    fun observeSpotWithPhotos(spotId: Long, userId: Long): Flow<SpotWithPhotos?>

    @Transaction
    @Query("SELECT * FROM spots WHERE id = :spotId AND user_id = :userId LIMIT 1")
    suspend fun getSpotWithPhotos(spotId: Long, userId: Long): SpotWithPhotos?

    @Query("UPDATE spots SET attempts = attempts + 1, updated_at = :now WHERE id = :spotId AND user_id = :userId")
    suspend fun incrementAttempts(spotId: Long, userId: Long, now: Long = System.currentTimeMillis())

    @Query("UPDATE spots SET attempts = MAX(0, attempts - 1), updated_at = :now WHERE id = :spotId AND user_id = :userId")
    suspend fun decrementAttempts(spotId: Long, userId: Long, now: Long = System.currentTimeMillis())

    @Query("UPDATE spots SET tops = tops + 1, updated_at = :now WHERE id = :spotId AND user_id = :userId")
    suspend fun incrementTops(spotId: Long, userId: Long, now: Long = System.currentTimeMillis())

    @Query("UPDATE spots SET tops = MAX(0, tops - 1), updated_at = :now WHERE id = :spotId AND user_id = :userId")
    suspend fun decrementTops(spotId: Long, userId: Long, now: Long = System.currentTimeMillis())

    @Query("UPDATE spots SET is_favorite = :isFavorite, updated_at = :now WHERE id = :spotId AND user_id = :userId")
    suspend fun setFavorite(spotId: Long, userId: Long, isFavorite: Boolean, now: Long = System.currentTimeMillis())

    @Query("SELECT COUNT(*) FROM spots WHERE user_id = :userId")
    fun observeSpotCount(userId: Long): Flow<Int>

    @Query("SELECT COALESCE(SUM(tops), 0) FROM spots WHERE user_id = :userId")
    fun observeTotalTops(userId: Long): Flow<Int>
}
