package com.ekideno.pair.data.lesson

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import com.ekideno.pair.data.model.Lesson
import com.ekideno.pair.data.model.LessonType
import com.ekideno.pair.data.model.WeekType
import java.time.LocalTime

class Converters {
    @TypeConverter
    fun fromLocalTime(value: LocalTime?): String? = value?.toString()

    @TypeConverter
    fun toLocalTime(value: String?): LocalTime? = value?.let(LocalTime::parse)

    @TypeConverter
    fun fromLessonType(value: LessonType?): String? = value?.name

    @TypeConverter
    fun toLessonType(value: String?): LessonType? =
        value?.let { LessonType.entries.firstOrNull { t -> t.name == it } }

    @TypeConverter
    fun fromWeekType(value: WeekType?): String? = value?.name

    @TypeConverter
    fun toWeekType(value: String?): WeekType? =
        value?.let { WeekType.entries.firstOrNull { t -> t.name == it } }
}

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("UPDATE lessons SET weekType = 'UPPER' WHERE weekType = 'ODD'")
        db.execSQL("UPDATE lessons SET weekType = 'LOWER' WHERE weekType = 'EVEN'")
    }
}

@Database(
    entities = [Lesson::class],
    version = 2,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun lessonDao(): LessonDao
}
