package pl.pum.topspot.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import pl.pum.topspot.data.local.entity.UserEntity
import pl.pum.topspot.data.model.GradeScale

@Dao
interface UserDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: UserEntity): Long

    @Query("SELECT * FROM users WHERE username = :username COLLATE NOCASE LIMIT 1")
    suspend fun getUserByUsername(username: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
    suspend fun getUserById(userId: Long): UserEntity?

    @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
    fun observeUser(userId: Long): Flow<UserEntity?>

    @Query("UPDATE users SET preferred_scale = :scale WHERE id = :userId")
    suspend fun updatePreferredScale(userId: Long, scale: GradeScale)

    @Query("UPDATE users SET password_hash = :passwordHash, password_salt = :passwordSalt WHERE id = :userId")
    suspend fun updatePassword(userId: Long, passwordHash: String, passwordSalt: String)
}
