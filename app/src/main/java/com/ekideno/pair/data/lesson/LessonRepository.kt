package com.ekideno.pair.data.lesson

import android.content.Context
import androidx.room.Room
import com.ekideno.pair.data.model.Lesson
import kotlinx.coroutines.flow.Flow

object LessonRepository {

    private const val DB_NAME = "pair.db"

    lateinit var database: AppDatabase
        private set

    fun init(context: Context) {
        if (!::database.isInitialized) {
            database = Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                DB_NAME
            )
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .build()
        }
    }

    fun observeAll(): Flow<List<Lesson>> = database.lessonDao().observeAll()

    fun observeByDay(day: Int): Flow<List<Lesson>> = database.lessonDao().observeByDay(day)

    suspend fun getAll(): List<Lesson> = database.lessonDao().getAll()

    suspend fun getById(id: Long): Lesson? = database.lessonDao().getById(id)

    suspend fun insert(lesson: Lesson): Long = database.lessonDao().insert(lesson)

    suspend fun update(lesson: Lesson) = database.lessonDao().update(lesson)

    suspend fun delete(lesson: Lesson) = database.lessonDao().delete(lesson)

    suspend fun upsert(lesson: Lesson): Long =
        if (lesson.id == 0L) insert(lesson) else {
            update(lesson)
            lesson.id
        }

    suspend fun clear() = database.lessonDao().clear()

    suspend fun count(): Int = database.lessonDao().count()
}
