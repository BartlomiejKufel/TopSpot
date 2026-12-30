package pl.pum.topspot.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import pl.pum.topspot.data.local.entity.SpotPhotoEntity

@Dao
interface SpotPhotoDao {

    @Query("SELECT * FROM spot_photos WHERE spot_id = :spotId ORDER BY sort_order ASC")
    suspend fun getPhotosForSpot(spotId: Long): List<SpotPhotoEntity>

    @Query("SELECT COUNT(*) FROM spot_photos WHERE spot_id = :spotId")
    suspend fun countPhotosForSpot(spotId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPhotos(photos: List<SpotPhotoEntity>)

    @Query("DELETE FROM spot_photos WHERE id = :photoId")
    suspend fun deletePhotoById(photoId: Long)

    @Query("DELETE FROM spot_photos WHERE spot_id = :spotId")
    suspend fun deletePhotosForSpot(spotId: Long)
}
