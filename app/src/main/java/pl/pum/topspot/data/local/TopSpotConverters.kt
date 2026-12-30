package pl.pum.topspot.data.local

import androidx.room.TypeConverter
import pl.pum.topspot.data.model.GradeScale
import pl.pum.topspot.data.model.SpotCategory

class TopSpotConverters {

    @TypeConverter
    fun fromGradeScale(value: GradeScale): String = value.name

    @TypeConverter
    fun toGradeScale(value: String): GradeScale = GradeScale.valueOf(value)

    @TypeConverter
    fun fromSpotCategory(value: SpotCategory): String = value.name

    @TypeConverter
    fun toSpotCategory(value: String): SpotCategory = SpotCategory.valueOf(value)
}
