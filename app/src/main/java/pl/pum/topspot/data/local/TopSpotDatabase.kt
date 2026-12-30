package pl.pum.topspot.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import pl.pum.topspot.data.local.dao.SpotDao
import pl.pum.topspot.data.local.dao.SpotPhotoDao
import pl.pum.topspot.data.local.dao.UserDao
import pl.pum.topspot.data.local.entity.SpotEntity
import pl.pum.topspot.data.local.entity.SpotPhotoEntity
import pl.pum.topspot.data.local.entity.UserEntity

@Database(
    entities = [
        UserEntity::class,
        SpotEntity::class,
        SpotPhotoEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(TopSpotConverters::class)
abstract class TopSpotDatabase : RoomDatabase() {

    abstract fun userDao(): UserDao
    abstract fun spotDao(): SpotDao
    abstract fun spotPhotoDao(): SpotPhotoDao

    companion object {
        private const val DATABASE_NAME = "topspot.db"

        @Volatile
        private var INSTANCE: TopSpotDatabase? = null

        fun getInstance(context: Context): TopSpotDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TopSpotDatabase::class.java,
                    DATABASE_NAME
                ).build().also { INSTANCE = it }
            }
        }
    }
}
