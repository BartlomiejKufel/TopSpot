package pl.pum.topspot.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import pl.pum.topspot.data.model.SpotCategory

@Entity(
    tableName = "spots",
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["user_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["user_id"]),
        Index(value = ["user_id", "grade_level"]),
        Index(value = ["user_id", "is_favorite"])
    ]
)
data class SpotEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    @ColumnInfo(name = "user_id")
    val userId: Long,
    val name: String,
    val category: SpotCategory,
    val latitude: Double,
    val longitude: Double,
    @ColumnInfo(name = "grade_v")
    val gradeV: String,
    @ColumnInfo(name = "grade_fr")
    val gradeFr: String,
    @ColumnInfo(name = "grade_level")
    val gradeLevel: Int,
    val notes: String = "",
    val attempts: Int = 0,
    val tops: Int = 0,
    @ColumnInfo(name = "is_favorite")
    val isFavorite: Boolean = false,
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis()
)
