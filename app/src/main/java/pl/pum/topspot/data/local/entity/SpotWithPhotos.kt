package pl.pum.topspot.data.local.entity

import androidx.room.Embedded
import androidx.room.Relation

data class SpotWithPhotos(
    @Embedded val spot: SpotEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "spot_id"
    )
    val photos: List<SpotPhotoEntity>
) {
    val sortedPhotos: List<SpotPhotoEntity>
        get() = photos.sortedBy { it.sortOrder }

    val coverPhotoPath: String?
        get() = sortedPhotos.firstOrNull()?.localPath

    val isTopped: Boolean
        get() = spot.tops >= 1
}
