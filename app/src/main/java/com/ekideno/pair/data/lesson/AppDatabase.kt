package com.ekideno.pair.data.lesson

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import com.ekideno.pair.data.model.Lesson
import com.ekideno.pair.data.model.LessonFile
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

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS lesson_files (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "subject TEXT NOT NULL, " +
                "fileName TEXT NOT NULL, " +
                "storedName TEXT NOT NULL, " +
                "mimeType TEXT, " +
                "sizeBytes INTEGER NOT NULL, " +
                "addedAt INTEGER NOT NULL)"
        )
    }
}

@Database(
    entities = [Lesson::class, LessonFile::class],
    version = 3,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun lessonDao(): LessonDao

    abstract fun lessonFileDao(): LessonFileDao
}
