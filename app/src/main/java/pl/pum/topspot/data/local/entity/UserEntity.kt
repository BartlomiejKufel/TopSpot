package pl.pum.topspot.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import pl.pum.topspot.data.model.GradeScale

@Entity(
    tableName = "users",
    indices = [Index(value = ["username"], unique = true)]
)
data class UserEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    @ColumnInfo(collate = ColumnInfo.NOCASE)
    val username: String,
    @ColumnInfo(name = "password_hash")
    val passwordHash: String,
    @ColumnInfo(name = "password_salt")
    val passwordSalt: String,
    @ColumnInfo(name = "preferred_scale")
    val preferredScale: GradeScale = GradeScale.V_SCALE,
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis()
)
